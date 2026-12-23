package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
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

    // Zbog zastite od nabrajanja emailova Firebase ne kaze da li je pogresan email ili lozinka.
    private static NalogException prevediPrijavu(Exception e) {
        if (e instanceof FirebaseAuthInvalidCredentialsException || e instanceof FirebaseAuthInvalidUserException) {
            return new NalogException(Razlog.POGRESNI_PODACI, e);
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
