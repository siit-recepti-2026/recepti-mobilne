package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Omiljeni recepti prijavljenog korisnika (sekcija 2.2): korisnici/{uid}/omiljeni/{receptId}.
// Lista je privatna; pravila pristupa dozvoljavaju je samo vlasniku.
public class OmiljeniRepository {

    private static final String TAG = "OmiljeniRepository";
    private static final String KORISNICI = "korisnici";
    private static final String OMILJENI = "omiljeni";
    private static final String DATUM_DODAVANJA = "datumDodavanja";

    private static OmiljeniRepository instanca;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    private OmiljeniRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public static synchronized OmiljeniRepository getInstance() {
        if (instanca == null) {
            instanca = new OmiljeniRepository();
        }
        return instanca;
    }

    public void jeOmiljen(String receptId, Callback<Boolean> callback) {
        CollectionReference omiljeni = omiljeni();
        if (omiljeni == null) {
            callback.uspeh(false);
            return;
        }
        omiljeni.document(receptId).get()
                .addOnSuccessListener(dokument -> callback.uspeh(dokument.exists()))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Provera omiljenog recepta " + receptId + " nije uspela", e);
                    callback.greska(e);
                });
    }

    public void dodaj(String receptId, Callback<Void> callback) {
        CollectionReference omiljeni = omiljeni();
        if (omiljeni == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        // Pravila traze vreme servera, pa se datum ne uzima sa telefona
        omiljeni.document(receptId)
                .set(Collections.singletonMap(DATUM_DODAVANJA, FieldValue.serverTimestamp()))
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Dodavanje u omiljene nije uspelo", e);
                    callback.greska(e);
                });
    }

    public void ukloni(String receptId, Callback<Void> callback) {
        CollectionReference omiljeni = omiljeni();
        if (omiljeni == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        omiljeni.document(receptId).delete()
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Uklanjanje iz omiljenih nije uspelo", e);
                    callback.greska(e);
                });
    }

    // Id-jevi omiljenih recepata, poslednje dodat prvi; null ako citanje nije uspelo.
    // Ostaju i id-jevi obrisanih recepata, a preskace ih ReceptRepository.getReceptiPoId.
    public LiveData<List<String>> getOmiljeniIds() {
        MutableLiveData<List<String>> rezultat = new MutableLiveData<>();
        CollectionReference omiljeni = omiljeni();
        if (omiljeni == null) {
            rezultat.setValue(null);
            return rezultat;
        }
        omiljeni.orderBy(DATUM_DODAVANJA, Query.Direction.DESCENDING).get()
                .addOnSuccessListener(odgovor -> {
                    List<String> ids = new ArrayList<>();
                    for (DocumentSnapshot dokument : odgovor.getDocuments()) {
                        ids.add(dokument.getId());
                    }
                    rezultat.setValue(ids);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje omiljenih nije uspelo", e);
                    rezultat.setValue(null);
                });
        return rezultat;
    }

    @Nullable
    private CollectionReference omiljeni() {
        FirebaseUser korisnik = auth.getCurrentUser();
        return korisnik == null ? null
                : db.collection(KORISNICI).document(korisnik.getUid()).collection(OMILJENI);
    }
}
