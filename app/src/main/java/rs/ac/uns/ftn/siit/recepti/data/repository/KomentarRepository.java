package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Transaction;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Komentari na recepte, u recepti/{receptId}/komentari.
// Upisi idu kroz transakciju, jer ona bez interneta odmah javi gresku. Obican upis bi
// cekao da se veza vrati, pa korisnik ne bi znao da komentar nije objavljen.
public class KomentarRepository {

    private static final String OZNAKA = "KomentarRepository";

    private static KomentarRepository instanca;

    private final FirebaseFirestore baza = FirebaseFirestore.getInstance();

    private KomentarRepository() {
    }

    public static synchronized KomentarRepository getInstance() {
        if (instanca == null) {
            instanca = new KomentarRepository();
        }
        return instanca;
    }

    // Komentari i odgovori koji nisu obrisani. Vrednost je null ako citanje ne uspe.
    public LiveData<List<Komentar>> getKomentari(String receptId) {
        return new PraceniKomentari(kolekcija(receptId).whereEqualTo("obrisan", false));
    }

    // roditeljId je komentar na koji se odgovara, ili null za komentar na recept.
    public void dodaj(String receptId, String autorId, String tekst, List<String> slikeIds,
                      @Nullable String roditeljId, Callback<Void> callback) {
        DocumentReference autor = baza.collection("korisnici").document(autorId);
        DocumentReference novi = kolekcija(receptId).document();
        izvrsi(transakcija -> {
            Komentar komentar = new Komentar();
            komentar.setTekst(tekst);
            komentar.setSlikeIds(slikeIds);
            komentar.setAutorId(autorId);
            komentar.setAutorKorisnickoIme(transakcija.get(autor).getString("korisnickoIme"));
            komentar.setRoditeljId(roditeljId);
            transakcija.set(novi, komentar);
            return null;
        }, callback);
    }

    public void izmeni(String receptId, String komentarId, String tekst, List<String> slikeIds,
                       Callback<Void> callback) {
        izvrsi(transakcija -> {
            transakcija.update(kolekcija(receptId).document(komentarId),
                    "tekst", tekst, "slikeIds", slikeIds, "izmenjen", true);
            return null;
        }, callback);
    }

    // Obelezava samo ovaj komentar. Odgovori na njega se vise ne prikazuju (vidi Diskusija).
    public void obrisi(String receptId, String komentarId, Callback<Void> callback) {
        izvrsi(transakcija -> {
            transakcija.update(kolekcija(receptId).document(komentarId), "obrisan", true);
            return null;
        }, callback);
    }

    private void izvrsi(Transaction.Function<Void> upis, Callback<Void> callback) {
        baza.runTransaction(upis).addOnSuccessListener(callback::uspeh).addOnFailureListener(e -> {
            Log.e(OZNAKA, "Komentar nije sacuvan", e);
            callback.greska(e);
        });
    }

    private CollectionReference kolekcija(String receptId) {
        return baza.collection("recepti").document(receptId).collection("komentari");
    }

    // Prati promene u bazi samo dok neki ekran posmatra podatke.
    private static final class PraceniKomentari extends MutableLiveData<List<Komentar>> {

        private final Query upit;
        private ListenerRegistration slusac;

        PraceniKomentari(Query upit) {
            this.upit = upit;
        }

        @Override
        protected void onActive() {
            slusac = upit.addSnapshotListener((snimak, greska) -> {
                if (greska != null || snimak == null) {
                    Log.e(OZNAKA, "Komentari nisu ucitani", greska);
                    setValue(null);
                    return;
                }
                setValue(snimak.toObjects(Komentar.class));
            });
        }

        @Override
        protected void onInactive() {
            slusac.remove();
        }
    }
}