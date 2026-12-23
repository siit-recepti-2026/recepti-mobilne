package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Nalozi i profili: Firebase Authentication i kolekcije korisnici i korisnickaImena.
public class KorisnikRepository {

    private static final String TAG = "KorisnikRepository";
    private static final String KORISNICI = "korisnici";
    private static final String KORISNICKA_IMENA = "korisnickaImena";
    private static final String ULOGA_KORISNIK = "KORISNIK";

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
        profil.put("uloga", ULOGA_KORISNIK);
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

    private static NalogException prevedi(Exception e) {
        Razlog razlog;
        if (e instanceof FirebaseAuthUserCollisionException) {
            razlog = Razlog.EMAIL_ZAUZET;
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            razlog = Razlog.SLABA_LOZINKA;
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            razlog = Razlog.EMAIL_NEISPRAVAN;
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
