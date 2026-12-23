package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.MainThread;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import rs.ac.uns.ftn.siit.recepti.data.model.StanjeSesije;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.Uloga;

public final class SesijaKorisnika {
    private static final String PODESAVANJA = "sesija_korisnika";
    private static final String KORISNIK_ID = "korisnikId";
    private static final String ULOGA = "uloga";

    private static SesijaKorisnika instanca;

    private final FirebaseAuth auth;
    private final FirebaseFirestore baza;
    private final SharedPreferences podaci;
    private final MutableLiveData<StanjeSesije> stanje = new MutableLiveData<>(StanjeSesije.gost());
    private ListenerRegistration pracenjeProfila;
    private String praceniKorisnik;
    private long verzijaSesije;

    private SesijaKorisnika(Context context) {
        podaci = context.getApplicationContext().getSharedPreferences(PODESAVANJA, Context.MODE_PRIVATE);
        auth = FirebaseAuth.getInstance();
        baza = FirebaseFirestore.getInstance();
        osvezi();
        auth.addIdTokenListener((FirebaseAuth.IdTokenListener) firebaseAuth -> osvezi());
    }

    // Jedna sesija za sve ekrane. Firebase sam trajno čuva autentifikaciju.
    @MainThread
    public static synchronized SesijaKorisnika getInstance(Context context) {
        if (instanca == null) {
            instanca = new SesijaKorisnika(context);
        }
        return instanca;
    }

    public LiveData<StanjeSesije> getStanje() {
        return stanje;
    }

    @Nullable
    public String getKorisnikId() {
        return trenutnoStanje().getKorisnikId();
    }

    @Nullable
    public Uloga getUloga() {
        return trenutnoStanje().getUloga();
    }

    public boolean jePrijavljen() {
        return trenutnoStanje().jePrijavljen();
    }

    public boolean jeAdmin() {
        return trenutnoStanje().jeAdmin();
    }

    private StanjeSesije trenutnoStanje() {
        StanjeSesije vrednost = stanje.getValue();
        FirebaseUser korisnik = auth.getCurrentUser();
        if (vrednost == null || korisnik == null || !korisnik.isEmailVerified()
                || !korisnik.getUid().equals(vrednost.getKorisnikId())) {
            return StanjeSesije.gost();
        }
        return vrednost;
    }

    // Poziva se automatski kada se promeni Firebase sesija ili nakon potvrde mejla.
    @MainThread
    public void osvezi() {
        FirebaseUser korisnik = auth.getCurrentUser();
        if (korisnik == null || !korisnik.isEmailVerified()) {
            obrisiSesiju();
            return;
        }

        String uid = korisnik.getUid();
        if (uid.equals(praceniKorisnik)) {
            return;
        }
        zaustaviPracenje();
        praceniKorisnik = uid;

        // Keš pripada samo istom Firebase nalogu. Admin pristup se potvrđuje iz baze.
        if (!uid.equals(podaci.getString(KORISNIK_ID, null))) {
            podaci.edit().clear().putString(KORISNIK_ID, uid).apply();
        }
        prikaziSacuvanuSesiju(uid);
        long verzija = verzijaSesije;

        pracenjeProfila = baza.collection("korisnici").document(uid)
                .addSnapshotListener(MetadataChanges.INCLUDE, (profil, greska) -> {
                    FirebaseUser aktivniKorisnik = auth.getCurrentUser();
                    if (verzija != verzijaSesije || !uid.equals(praceniKorisnik)
                            || aktivniKorisnik == null || !uid.equals(aktivniKorisnik.getUid())
                            || !aktivniKorisnik.isEmailVerified()) {
                        return;
                    }
                    if (greska != null || profil == null || profil.getMetadata().isFromCache()
                            || profil.getMetadata().hasPendingWrites()) {
                        prikaziSacuvanuSesiju(uid);
                        return;
                    }
                    Object uloga = profil.get("uloga");
                    if (!profil.exists() || Boolean.TRUE.equals(profil.get("obrisan"))
                            || (!"KORISNIK".equals(uloga) && !"ADMINISTRATOR".equals(uloga))) {
                        podaci.edit().clear().apply();
                        stanje.setValue(StanjeSesije.gost());
                        return;
                    }
                    Uloga potvrdjenaUloga = Uloga.valueOf((String) uloga);
                    podaci.edit().putString(KORISNIK_ID, uid)
                            .putString(ULOGA, potvrdjenaUloga.name()).apply();
                    stanje.setValue(StanjeSesije.prijavljen(uid, potvrdjenaUloga));
                });
    }

    private void prikaziSacuvanuSesiju(String uid) {
        // Lokalna kopija uloge nikada sama ne daje administratorska ovlašćenja.
        stanje.setValue(StanjeSesije.izSacuvanihPodataka(uid,
                podaci.getString(KORISNIK_ID, null), podaci.getString(ULOGA, null)));
    }

    @MainThread
    public void odjavi() {
        auth.signOut();
        obrisiSesiju();
    }

    private void obrisiSesiju() {
        zaustaviPracenje();
        podaci.edit().clear().apply();
        stanje.setValue(StanjeSesije.gost());
    }

    private void zaustaviPracenje() {
        ++verzijaSesije;
        if (pracenjeProfila != null) {
            pracenjeProfila.remove();
            pracenjeProfila = null;
        }
        praceniKorisnik = null;
    }
}
