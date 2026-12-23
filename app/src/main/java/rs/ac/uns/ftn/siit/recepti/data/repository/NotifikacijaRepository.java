package rs.ac.uns.ftn.siit.recepti.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.Notifikacija;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public final class NotifikacijaRepository {
    private static NotifikacijaRepository instanca;
    private final FirebaseFirestore baza = FirebaseFirestore.getInstance();
    private final Map<String, NotifikacijeKorisnika> liste = new HashMap<>();

    private NotifikacijaRepository() { }

    public static synchronized NotifikacijaRepository getInstance() {
        if (instanca == null) instanca = new NotifikacijaRepository();
        return instanca;
    }

    private CollectionReference kolekcija(String uid) {
        return baza.collection("korisnici").document(uid).collection("notifikacije");
    }

    public LiveData<List<Notifikacija>> getNotifikacije(String uid) {
        return lista(uid);
    }

    public LiveData<Exception> getGreska(String uid) {
        return lista(uid).greska;
    }

    // Firestore lokalno prihvata upis i kada nema mreže, pa ga šalje po povratku veze.
    public Notifikacija sacuvaj(String primalacId, TipNotifikacije tip, String naslov, String tekst,
                               String link, Callback<Notifikacija> callback) {
        DocumentReference dokument = kolekcija(primalacId).document();
        Notifikacija n = new Notifikacija(dokument.getId(), naslov, tekst, tip, new Date(), link);
        dokument.set(n).addOnSuccessListener(v -> callback.uspeh(n))
                .addOnFailureListener(callback::greska);
        return n;
    }

    public void oznaciProcitano(String uid, String id, boolean procitana, Callback<Void> callback) {
        kolekcija(uid).document(id).update("procitana", procitana)
                .addOnSuccessListener(callback::uspeh).addOnFailureListener(callback::greska);
    }

    private synchronized NotifikacijeKorisnika lista(String uid) {
        return liste.computeIfAbsent(uid, NotifikacijeKorisnika::new);
    }

    private final class NotifikacijeKorisnika extends MutableLiveData<List<Notifikacija>> {
        private final String uid;
        private final MutableLiveData<Exception> greska = new MutableLiveData<>();
        private ListenerRegistration slusac;

        NotifikacijeKorisnika(String uid) { this.uid = uid; }

        @Override protected void onActive() {
            super.onActive();
            slusac = kolekcija(uid).orderBy("datum", Query.Direction.DESCENDING)
                    .addSnapshotListener((snimak, e) -> {
                        if (e != null) {
                            greska.setValue(e);
                        } else if (snimak != null) {
                            greska.setValue(null);
                            setValue(snimak.toObjects(Notifikacija.class));
                        }
                    });
        }

        @Override protected void onInactive() {
            if (slusac != null) {
                slusac.remove();
                slusac = null;
            }
            setValue(null);
            super.onInactive();
        }
    }
}
