package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.util.LruCache;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rs.ac.uns.ftn.siit.recepti.data.model.Slika;
import rs.ac.uns.ftn.siit.recepti.util.Callback;
import rs.ac.uns.ftn.siit.recepti.util.ObradaSlike;

// Jedino mesto koje zna gde se slike cuvaju. Svaka slika ima dva dokumenta:
// slike/{id} (do 1024 px) i slike/{id}_mala (do 300 px, za liste).
public class SlikaRepository {

    private static final String TAG = "SlikaRepository";
    private static final String SLIKE = "slike";
    private static final String SUFIKS_MALA = "_mala";

    private static SlikaRepository instanca;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    private final ExecutorService pozadina = Executors.newFixedThreadPool(2);
    private final Handler glavnaNit = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> kes;

    private SlikaRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        int kesKb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        kes = new LruCache<String, Bitmap>(kesKb) {
            @Override
            protected int sizeOf(String kljuc, Bitmap slika) {
                return slika.getByteCount() / 1024;
            }
        };
    }

    public static synchronized SlikaRepository getInstance() {
        if (instanca == null) {
            instanca = new SlikaRepository();
        }
        return instanca;
    }

    // Obradjuje izabranu sliku i upisuje obe verzije; callback dobija id slike.
    public void sacuvaj(Context context, Uri uri, Callback<String> callback) {
        FirebaseUser korisnik = auth.getCurrentUser();
        if (korisnik == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        Context aplikacija = context.getApplicationContext();
        pozadina.execute(() -> {
            ObradaSlike.Rezultat rezultat;
            try {
                rezultat = ObradaSlike.obradi(aplikacija, uri);
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                Log.e(TAG, "Obrada slike nije uspela", e);
                glavnaNit.post(() -> callback.greska(new IOException("Slika ne moze da se obradi", e)));
                return;
            }

            String uid = korisnik.getUid();
            DocumentReference velika = db.collection(SLIKE).document();
            DocumentReference mala = db.collection(SLIKE).document(velika.getId() + SUFIKS_MALA);
            WriteBatch upis = db.batch();
            upis.set(velika, new Slika(uBase64(rezultat.velika), uid, rezultat.sirina, rezultat.visina));
            upis.set(mala, new Slika(uBase64(rezultat.mala), uid, rezultat.malaSirina, rezultat.malaVisina));
            upis.commit()
                    .addOnSuccessListener(v -> callback.uspeh(velika.getId()))
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Upis slike nije uspeo", e);
                        callback.greska(e);
                    });
        });
    }

    // mala = true za liste i sicice, false za detalje.
    public void ucitaj(String slikaId, boolean mala, Callback<Bitmap> callback) {
        String id = mala ? slikaId + SUFIKS_MALA : slikaId;
        Bitmap uKesu = kes.get(id);
        if (uKesu != null) {
            callback.uspeh(uKesu);
            return;
        }
        db.collection(SLIKE).document(id).get()
                .addOnSuccessListener(dokument -> {
                    String podaci = dokument.getString("podaci");
                    if (podaci == null) {
                        callback.greska(new IOException("Slika " + id + " ne postoji"));
                        return;
                    }
                    pozadina.execute(() -> {
                        byte[] bajtovi = Base64.decode(podaci, Base64.NO_WRAP);
                        Bitmap slika = BitmapFactory.decodeByteArray(bajtovi, 0, bajtovi.length);
                        glavnaNit.post(() -> {
                            if (slika == null) {
                                callback.greska(new IOException("Slika " + id + " ne moze da se dekoduje"));
                                return;
                            }
                            kes.put(id, slika);
                            callback.uspeh(slika);
                        });
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje slike " + id + " nije uspelo", e);
                    callback.greska(e);
                });
    }

    // Brise obe verzije; pravila dozvoljavaju samo vlasniku slike.
    public void obrisi(String slikaId, Callback<Void> callback) {
        WriteBatch upis = db.batch();
        upis.delete(db.collection(SLIKE).document(slikaId));
        upis.delete(db.collection(SLIKE).document(slikaId + SUFIKS_MALA));
        upis.commit()
                .addOnSuccessListener(v -> {
                    kes.remove(slikaId);
                    kes.remove(slikaId + SUFIKS_MALA);
                    callback.uspeh(null);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Brisanje slike " + slikaId + " nije uspelo", e);
                    callback.greska(e);
                });
    }

    private static String uBase64(byte[] bajtovi) {
        return Base64.encodeToString(bajtovi, Base64.NO_WRAP);
    }
}
