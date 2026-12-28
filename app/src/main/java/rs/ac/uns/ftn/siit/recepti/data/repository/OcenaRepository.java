package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.Ocena;
import rs.ac.uns.ftn.siit.recepti.domain.ProsekOcena;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Ocene recepata, u recepti/{receptId}/ocene/{korisnikId}.
// Id dokumenta je id korisnika, pa jedan korisnik ima najvise jednu ocenu po receptu.
public class OcenaRepository {

    private static final String OZNAKA = "OcenaRepository";
    private static final String OCENE = "ocene";

    private static OcenaRepository instanca;

    private final FirebaseFirestore baza = FirebaseFirestore.getInstance();

    private OcenaRepository() {
    }

    public static synchronized OcenaRepository getInstance() {
        if (instanca == null) {
            instanca = new OcenaRepository();
        }
        return instanca;
    }

    // Ocena koju je korisnik dao receptu. Vrednost je 0 ako ga nije ocenio ili ako citanje ne uspe.
    public LiveData<Integer> getMojaOcena(String receptId, String korisnikId) {
        return new PracenaOcena(ocena(receptId, korisnikId));
    }

    // Upisuje ocenu i odmah menja prosek i broj ocena u receptu.
    // Transakcija upisuje ili sve ili nista. Ako neko drugi u istom trenutku oceni recept,
    // Firestore je sam ponavlja sa novim podacima, pa se nijedna ocena ne izgubi.
    public void oceni(String receptId, String korisnikId, int novaOcena, Callback<ProsekOcena> callback) {
        DocumentReference recept = baza.collection("recepti").document(receptId);
        DocumentReference mojaOcena = ocena(receptId, korisnikId);
        baza.runTransaction(transakcija -> {
            // U transakciji sva citanja moraju biti pre upisa
            DocumentSnapshot procitanRecept = transakcija.get(recept);
            Integer staraOcena = procitaj(transakcija.get(mojaOcena));
            Double prosek = procitanRecept.getDouble("prosecnaOcena");
            Long broj = procitanRecept.getLong("brojOcena");
            ProsekOcena novi = ProsekOcena.izracunaj(
                    prosek == null ? 0 : prosek, broj == null ? 0 : broj.intValue(), staraOcena, novaOcena);

            Map<String, Object> podaci = new HashMap<>();
            podaci.put("ocena", novaOcena);
            podaci.put("datum", FieldValue.serverTimestamp());
            transakcija.set(mojaOcena, podaci);
            transakcija.update(recept, "prosecnaOcena", novi.getProsek(), "brojOcena", novi.getBroj());
            return novi;
        }).addOnSuccessListener(callback::uspeh).addOnFailureListener(e -> {
            Log.e(OZNAKA, "Ocena nije sacuvana", e);
            callback.greska(e);
        });
    }

    // Sve ocene date ili promenjene od zadatog datuma, za popularne recepte (sekcija 7).
    // Vrednost je null ako citanje ne uspe.
    public LiveData<List<Ocena>> getOceneOd(Date datum) {
        MutableLiveData<List<Ocena>> rezultat = new MutableLiveData<>();
        baza.collectionGroup(OCENE).whereGreaterThanOrEqualTo("datum", datum).get()
                .addOnSuccessListener(odgovor -> {
                    List<Ocena> ocene = new ArrayList<>();
                    for (DocumentSnapshot dokument : odgovor.getDocuments()) {
                        Integer ocena = procitaj(dokument);
                        // Dokument stoji u recepti/{receptId}/ocene, pa je recept dva nivoa iznad njega
                        DocumentReference recept = dokument.getReference().getParent().getParent();
                        if (ocena != null && recept != null) {
                            ocene.add(new Ocena(recept.getId(), ocena, dokument.getDate("datum")));
                        }
                    }
                    rezultat.setValue(ocene);
                })
                .addOnFailureListener(e -> {
                    Log.e(OZNAKA, "Ocene nisu ucitane", e);
                    rezultat.setValue(null);
                });
        return rezultat;
    }

    private DocumentReference ocena(String receptId, String korisnikId) {
        return baza.collection("recepti").document(receptId).collection(OCENE).document(korisnikId);
    }

    private static Integer procitaj(DocumentSnapshot dokument) {
        Long ocena = dokument.getLong("ocena");
        return ocena == null ? null : ocena.intValue();
    }

    // Prati promene u bazi samo dok neki ekran posmatra podatke.
    private static final class PracenaOcena extends MutableLiveData<Integer> {

        private final DocumentReference dokument;
        private ListenerRegistration slusac;

        PracenaOcena(DocumentReference dokument) {
            this.dokument = dokument;
        }

        @Override
        protected void onActive() {
            slusac = dokument.addSnapshotListener((snimak, greska) -> {
                if (greska != null || snimak == null) {
                    Log.e(OZNAKA, "Moja ocena nije ucitana", greska);
                    setValue(0);
                    return;
                }
                Integer ocena = procitaj(snimak);
                setValue(ocena == null ? 0 : ocena);
            });
        }

        @Override
        protected void onInactive() {
            slusac.remove();
        }
    }
}