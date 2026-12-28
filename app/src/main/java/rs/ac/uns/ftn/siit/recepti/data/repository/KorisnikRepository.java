package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.Uloga;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Nalozi i profili: Firebase Authentication i kolekcije korisnici i korisnickaImena.
public class KorisnikRepository {

    private static final String TAG = "KorisnikRepository";
    private static final String KORISNICI = "korisnici";
    private static final String KORISNICKA_IMENA = "korisnickaImena";

    private static KorisnikRepository instanca;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    private KorisnikRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        auth.setLanguageCode("sr");
    }

    public static synchronized KorisnikRepository getInstance() {
        if (instanca == null) {
            instanca = new KorisnikRepository();
        }
        return instanca;
    }

    // Pravi nalog i profil i salje aktivacioni mejl; callback dobija email na koji je mejl poslat.
    // Korisnik posle registracije nije prijavljen, jer nalog jos nije aktiviran.
    public void registruj(String korisnickoIme, String email, String lozinka, Callback<String> callback) {
        String ime = korisnickoIme.trim();
        String kljuc = ValidacijaNaloga.kljucImena(ime);
        db.collection(KORISNICKA_IMENA).document(kljuc).get()
                .addOnSuccessListener(dokument -> {
                    if (dokument.exists()) {
                        callback.greska(new NalogException(Razlog.KORISNICKO_IME_ZAUZETO));
                        return;
                    }
                    auth.createUserWithEmailAndPassword(email.trim(), lozinka)
                            .addOnSuccessListener(rezultat ->
                                    upisiProfil(rezultat.getUser(), ime, kljuc, callback))
                            .addOnFailureListener(e -> callback.greska(prevedi(e)));
                })
                .addOnFailureListener(e -> callback.greska(prevedi(e)));
    }

    private void upisiProfil(FirebaseUser korisnik, String ime, String kljuc, Callback<String> callback) {
        // Email iz naloga, a ne iz unosa: pravila ga porede sa emailom u tokenu
        String email = korisnik.getEmail();

        Map<String, Object> profil = new HashMap<>();
        profil.put("korisnickoIme", ime);
        profil.put("email", email);
        profil.put("uloga", Uloga.KORISNIK.name());
        profil.put("brojRecepata", 0);
        profil.put("obrisan", false);

        Map<String, Object> zauzetoIme = new HashMap<>();
        zauzetoIme.put("uid", korisnik.getUid());
        zauzetoIme.put("email", email);

        WriteBatch upis = db.batch();
        upis.set(db.collection(KORISNICKA_IMENA).document(kljuc), zauzetoIme);
        upis.set(db.collection(KORISNICI).document(korisnik.getUid()), profil);
        upis.commit()
                .addOnSuccessListener(v -> posaljiAktivaciju(korisnik, email, callback))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Upis profila nije uspeo, nalog se brise", e);
                    // Pravila odbijaju upis kada je ime u medjuvremenu zauzeo neko drugi
                    Razlog razlog = e instanceof FirebaseFirestoreException
                            && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED
                            ? Razlog.KORISNICKO_IME_ZAUZETO : prevedi(e).getRazlog();
                    korisnik.delete().addOnCompleteListener(t -> {
                        auth.signOut();
                        callback.greska(new NalogException(razlog, e));
                    });
                });
    }

    private void posaljiAktivaciju(FirebaseUser korisnik, String email, Callback<String> callback) {
        korisnik.sendEmailVerification().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) {
                // Nalog postoji; mejl moze ponovo da se posalje sa ekrana za prijavu
                Log.w(TAG, "Slanje aktivacionog mejla nije uspelo", t.getException());
            }
            auth.signOut();
            callback.uspeh(email);
        });
    }

    // Ulazi samo korisnik sa profilom i potvrdjenim emailom; inace se odmah odjavljuje.
    public void prijavi(String identifikator, String lozinka, Callback<Korisnik> callback) {
        prijaviNaFirebase(identifikator, lozinka, new Callback<FirebaseUser>() {
            @Override
            public void uspeh(FirebaseUser korisnik) {
                proveriProfil(korisnik, callback);
            }

            @Override
            public void greska(Exception e) {
                callback.greska(e);
            }
        });
    }

    private void proveriProfil(FirebaseUser korisnik, Callback<Korisnik> callback) {
        // Samo sa servera, da se nalog nikad ne obrise zbog zastarelog kesa
        db.collection(KORISNICI).document(korisnik.getUid()).get(Source.SERVER)
                .addOnSuccessListener(dokument -> {
                    if (!dokument.exists()) {
                        obrisiNezavrsenNalog(korisnik, callback);
                        return;
                    }
                    Korisnik profil = procitajProfil(dokument);
                    if (profil == null) {
                        odbij(Razlog.NEPOZNATO, callback);
                    } else if (profil.isObrisan()) {
                        odbij(Razlog.NALOG_OBRISAN, callback);
                    } else if (!korisnik.isEmailVerified()) {
                        odbij(Razlog.EMAIL_NIJE_POTVRDJEN, callback);
                    } else {
                        callback.uspeh(profil);
                    }
                })
                .addOnFailureListener(e -> {
                    auth.signOut();
                    callback.greska(prevedi(e));
                });
    }

    // Nalog bez profila ostaje kada registracija pukne na pola. Brise se da bi email mogao ponovo da se koristi.
    private void obrisiNezavrsenNalog(FirebaseUser korisnik, Callback<Korisnik> callback) {
        korisnik.delete().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) {
                Log.w(TAG, "Brisanje naloga bez profila nije uspelo", t.getException());
            }
            auth.signOut();
            callback.greska(new NalogException(Razlog.REGISTRACIJA_NIJE_ZAVRSENA));
        });
    }

    private void odbij(Razlog razlog, Callback<Korisnik> callback) {
        auth.signOut();
        callback.greska(new NalogException(razlog));
    }

    // Callback dobija false ako je email u medjuvremenu vec potvrdjen.
    public void posaljiAktivacijuPonovo(String identifikator, String lozinka, Callback<Boolean> callback) {
        prijaviNaFirebase(identifikator, lozinka, new Callback<FirebaseUser>() {
            @Override
            public void uspeh(FirebaseUser korisnik) {
                if (korisnik.isEmailVerified()) {
                    auth.signOut();
                    callback.uspeh(false);
                    return;
                }
                korisnik.sendEmailVerification().addOnCompleteListener(t -> {
                    auth.signOut();
                    if (t.isSuccessful()) {
                        callback.uspeh(true);
                    } else {
                        callback.greska(prevedi(t.getException()));
                    }
                });
            }

            @Override
            public void greska(Exception e) {
                callback.greska(e);
            }
        });
    }

    private void prijaviNaFirebase(String identifikator, String lozinka, Callback<FirebaseUser> callback) {
        String unos = identifikator.trim();
        if (ValidacijaNaloga.jeEmail(unos)) {
            prijaviEmailom(unos, lozinka, callback);
            return;
        }
        // Takvo ime ne postoji, a znak / bi napravio pogresnu putanju dokumenta
        if (ValidacijaNaloga.proveriKorisnickoIme(unos) != null) {
            callback.greska(new NalogException(Razlog.POGRESNI_PODACI));
            return;
        }
        db.collection(KORISNICKA_IMENA).document(ValidacijaNaloga.kljucImena(unos)).get()
                .addOnSuccessListener(dokument -> {
                    String email = dokument.getString("email");
                    if (email == null) {
                        callback.greska(new NalogException(Razlog.POGRESNI_PODACI));
                    } else {
                        prijaviEmailom(email, lozinka, callback);
                    }
                })
                .addOnFailureListener(e -> callback.greska(prevedi(e)));
    }

    private void prijaviEmailom(String email, String lozinka, Callback<FirebaseUser> callback) {
        auth.signInWithEmailAndPassword(email, lozinka)
                .addOnSuccessListener(rezultat -> callback.uspeh(rezultat.getUser()))
                .addOnFailureListener(e -> callback.greska(prevediPrijavu(e)));
    }

    // Za pokretanje aplikacije: Firebase pamti prijavu, a profil se ponovo cita jer uloga moze da se promeni.
    // Callback dobija null kada niko nije prijavljen.
    public void proveriPrijavu(Callback<Korisnik> callback) {
        if (!jePrijavljen()) {
            auth.signOut();
            callback.uspeh(null);
            return;
        }
        db.collection(KORISNICI).document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(dokument -> {
                    Korisnik profil = dokument.exists() ? procitajProfil(dokument) : null;
                    if (profil == null || profil.isObrisan()) {
                        auth.signOut();
                        callback.uspeh(null);
                    } else {
                        callback.uspeh(profil);
                    }
                })
                .addOnFailureListener(e -> callback.greska(prevedi(e)));
    }

    // Rucno upisan profil (na primer admin iz konzole) moze imati pogresnu ulogu
    @Nullable
    private static Korisnik procitajProfil(DocumentSnapshot dokument) {
        try {
            Korisnik profil = dokument.toObject(Korisnik.class);
            if (profil != null && profil.getUloga() == null) {
                profil.setUloga(Uloga.KORISNIK);
            }
            return profil;
        } catch (RuntimeException e) {
            Log.e(TAG, "Neispravan profil " + dokument.getId(), e);
            return null;
        }
    }

    public boolean jePrijavljen() {
        FirebaseUser korisnik = auth.getCurrentUser();
        return korisnik != null && korisnik.isEmailVerified();
    }

    @Nullable
    public String getUid() {
        return jePrijavljen() ? auth.getCurrentUser().getUid() : null;
    }

    public void odjavi() {
        auth.signOut();
    }

    // Lozinka

    // Firebase menja lozinku samo posle nedavne prijave, pa se stara lozinka prvo proverava ponovnom prijavom.
    public void promeniLozinku(String stara, String nova, Callback<Void> callback) {
        FirebaseUser korisnik = auth.getCurrentUser();
        if (korisnik == null || korisnik.getEmail() == null) {
            callback.greska(new NalogException(Razlog.NEPOZNATO));
            return;
        }
        AuthCredential podaci = EmailAuthProvider.getCredential(korisnik.getEmail(), stara);
        korisnik.reauthenticate(podaci)
                .addOnSuccessListener(v -> korisnik.updatePassword(nova)
                        .addOnSuccessListener(x -> callback.uspeh(null))
                        .addOnFailureListener(e -> callback.greska(prevediNovuLozinku(e))))
                .addOnFailureListener(e -> callback.greska(
                        e instanceof FirebaseAuthInvalidCredentialsException
                                ? new NalogException(Razlog.POGRESNA_STARA_LOZINKA, e) : prevedi(e)));
    }

    // Nepostojeci nalog se javlja kao uspeh, da se ne otkrije koji emailovi imaju nalog.
    public void posaljiResetLozinke(String email, Callback<Void> callback) {
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    if (e instanceof FirebaseAuthInvalidUserException) {
                        callback.uspeh(null);
                    } else {
                        callback.greska(prevedi(e));
                    }
                });
    }

    // Profil

    // Prati profil uzivo, pa se vidi i nova slika i promena broja recepata.
    // Vrednost je null ako profil ne postoji, ako je obrisan ili ako citanje nije uspelo.
    public LiveData<Korisnik> getProfil(String uid) {
        return new LiveData<Korisnik>() {
            private ListenerRegistration pracenje;

            @Override
            protected void onActive() {
                pracenje = db.collection(KORISNICI).document(uid).addSnapshotListener((dokument, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Citanje profila " + uid + " nije uspelo", e);
                        setValue(null);
                        return;
                    }
                    Korisnik profil = dokument != null && dokument.exists() ? procitajProfil(dokument) : null;
                    setValue(profil == null || profil.isObrisan() ? null : profil);
                });
            }

            @Override
            protected void onInactive() {
                if (pracenje != null) {
                    pracenje.remove();
                    pracenje = null;
                }
            }
        };
    }

    public void izmeniBiografiju(String biografija, Callback<Void> callback) {
        String tekst = biografija == null ? "" : biografija.trim();
        if (tekst.length() > ValidacijaNaloga.MAX_BIOGRAFIJA) {
            callback.greska(new IllegalArgumentException("Biografija je preduga"));
            return;
        }
        izmeniPolje("biografija", tekst.isEmpty() ? null : tekst, callback);
    }

    // null brise region. Vec objavljeni recepti cuvaju svoju kopiju regiona.
    public void izmeniRegion(@Nullable Lokacija region, Callback<Void> callback) {
        izmeniPolje("region", region == null ? null : uMapu(region), callback);
    }

    // Prvo se upise nova slika, pa profil, pa se brise stara; callback dobija id nove slike.
    public void promeniSliku(Context context, Uri uri, @Nullable String staraSlikaId, Callback<String> callback) {
        SlikaRepository slike = SlikaRepository.getInstance();
        slike.sacuvaj(context, uri, new Callback<String>() {
            @Override
            public void uspeh(String novaSlikaId) {
                izmeniPolje("slikaId", novaSlikaId, new Callback<Void>() {
                    @Override
                    public void uspeh(Void v) {
                        if (staraSlikaId != null) {
                            slike.obrisi(staraSlikaId, bezOdgovora("Brisanje stare slike nije uspelo"));
                        }
                        callback.uspeh(novaSlikaId);
                    }

                    @Override
                    public void greska(Exception e) {
                        slike.obrisi(novaSlikaId, bezOdgovora("Brisanje nekoriscene slike nije uspelo"));
                        callback.greska(e);
                    }
                });
            }

            @Override
            public void greska(Exception e) {
                callback.greska(e);
            }
        });
    }

    // Administrator dodeljuje ulogu drugom korisniku (sekcija 1); pravila dozvoljavaju samo ovu izmenu.
    // Korisnik dobija prava odmah u bazi, a u aplikaciji posle sledeceg pokretanja ili prijave.
    public void dodeliUloguAdministratora(String uid, Callback<Void> callback) {
        db.collection(KORISNICI).document(uid).update("uloga", Uloga.ADMINISTRATOR.name())
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Dodela uloge administratora nije uspela", e);
                    callback.greska(e);
                });
    }

    private void izmeniPolje(String polje, @Nullable Object vrednost, Callback<Void> callback) {
        String uid = getUid();
        if (uid == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        db.collection(KORISNICI).document(uid).update(polje, vrednost)
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Izmena polja " + polje + " nije uspela", e);
                    callback.greska(prevedi(e));
                });
    }

    private static Map<String, Object> uMapu(Lokacija lokacija) {
        Map<String, Object> mapa = new HashMap<>();
        mapa.put("drzava", lokacija.getDrzava());
        mapa.put("region", lokacija.getRegion());
        mapa.put("grad", lokacija.getGrad());
        mapa.put("lat", lokacija.getLat());
        mapa.put("lng", lokacija.getLng());
        return mapa;
    }

    private static <T> Callback<T> bezOdgovora(String poruka) {
        return new Callback<T>() {
            @Override
            public void uspeh(T rezultat) {
            }

            @Override
            public void greska(Exception e) {
                Log.w(TAG, poruka, e);
            }
        };
    }

    // Zbog zastite od nabrajanja emailova Firebase ne kaze da li je pogresan email ili lozinka.
    private static NalogException prevediPrijavu(Exception e) {
        if (e instanceof FirebaseAuthInvalidCredentialsException || e instanceof FirebaseAuthInvalidUserException) {
            return new NalogException(Razlog.POGRESNI_PODACI, e);
        }
        return prevedi(e);
    }

    // Posle uspesne ponovne prijave neispravni podaci mogu biti samo nova lozinka (npr. politika iz konzole)
    private static NalogException prevediNovuLozinku(Exception e) {
        if (e instanceof FirebaseAuthWeakPasswordException || e instanceof FirebaseAuthInvalidCredentialsException) {
            return new NalogException(Razlog.SLABA_LOZINKA, e);
        }
        return prevedi(e);
    }

    private static NalogException prevedi(Exception e) {
        Razlog razlog;
        if (e instanceof FirebaseAuthUserCollisionException) {
            razlog = Razlog.EMAIL_ZAUZET;
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            razlog = Razlog.SLABA_LOZINKA;
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            razlog = Razlog.EMAIL_NEISPRAVAN;
        } else if (e instanceof FirebaseTooManyRequestsException) {
            razlog = Razlog.PREVISE_POKUSAJA;
        } else if (e instanceof FirebaseNetworkException
                || (e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.UNAVAILABLE)) {
            razlog = Razlog.NEMA_MREZE;
        } else {
            Log.e(TAG, "Neocekivana greska pri radu sa nalogom", e);
            razlog = Razlog.NEPOZNATO;
        }
        return new NalogException(razlog, e);
    }
}
