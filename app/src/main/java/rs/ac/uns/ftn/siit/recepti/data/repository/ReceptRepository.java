package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.GreskaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.NeispravanReceptException;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaRecepta;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Jedino mesto koje cita i upisuje kolekciju recepti.
// Ostali delovi aplikacije rade sa receptima samo preko ovih metoda.
// Citanja vracaju LiveData koji dobije vrednost kad podaci stignu;
// ako citanje ne uspe, vrednost je null (jedan recept) ili prazna lista.
public class ReceptRepository {

    private static final String TAG = "ReceptRepository";
    private static final String RECEPTI = "recepti";
    private static final String KORISNICI = "korisnici";

    // Firestore dozvoljava najvise 30 vrednosti u jednom upitu "in"
    private static final int MAX_ID_U_UPITU = 30;

    // Polja koja autor sme da menja; ista lista stoji u firestore.rules
    private static final List<String> POLJA_ZA_IZMENU = Arrays.asList(
            "naziv", "tipJelaId", "tipoviObrokaIds", "tipoviIshraneIds", "brojPorcija",
            "ukupnoVremeMin", "glavnaSlikaId", "dodatneSlikeIds", "video", "poreklo", "prica",
            "sastojci", "namirnicaIds", "koraci", "opisIzmena");

    private static ReceptRepository instanca;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    private ReceptRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    public static synchronized ReceptRepository getInstance() {
        if (instanca == null) {
            instanca = new ReceptRepository();
        }
        return instanca;
    }

    // Citanje

    // Jedan recept; null ako ne postoji, ako je obrisan ili ako citanje nije uspelo.
    public LiveData<Recept> getRecept(String id) {
        MutableLiveData<Recept> rezultat = new MutableLiveData<>();
        db.collection(RECEPTI).document(id).get()
                .addOnSuccessListener(dokument -> {
                    Recept recept = dokument.exists() ? dokument.toObject(Recept.class) : null;
                    rezultat.setValue(recept != null && !recept.isObrisan() ? recept : null);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje recepta " + id + " nije uspelo", e);
                    rezultat.setValue(null);
                });
        return rezultat;
    }

    // Svi recepti koji nisu obrisani, najnoviji prvi. Koristi ih pretraga, koja filtrira u aplikaciji.
    public LiveData<List<Recept>> getAktivniRecepti() {
        return ucitajListu(aktivni().orderBy("datumKreiranja", Query.Direction.DESCENDING));
    }

    // Najnovijih "broj" recepata, za pocetnu stranu.
    public LiveData<List<Recept>> getNajnovijiRecepti(int broj) {
        return ucitajListu(aktivni()
                .orderBy("datumKreiranja", Query.Direction.DESCENDING)
                .limit(broj));
    }

    // Recepti jednog autora, za profil (sekcija 2.1).
    public LiveData<List<Recept>> getReceptiAutora(String autorId) {
        return ucitajListu(aktivni()
                .whereEqualTo("autorId", autorId)
                .orderBy("datumKreiranja", Query.Direction.DESCENDING));
    }

    // Modifikacije jednog recepta, za prikaz na originalu (sekcija 5).
    public LiveData<List<Recept>> getModifikacije(String originalId) {
        return ucitajListu(aktivni()
                .whereEqualTo("originalId", originalId)
                .orderBy("datumKreiranja", Query.Direction.DESCENDING));
    }

    // Recepti sa datim id-jevima, istim redosledom (npr. omiljeni ili nedavno pregledani).
    // Obrisani i nepostojeci recepti se preskacu.
    public LiveData<List<Recept>> getReceptiPoId(List<String> ids) {
        MutableLiveData<List<Recept>> rezultat = new MutableLiveData<>();
        List<String> jedinstveni = new ArrayList<>(new LinkedHashSet<>(ids));
        if (jedinstveni.isEmpty()) {
            rezultat.setValue(Collections.emptyList());
            return rezultat;
        }

        // Upit "in" prima najvise 30 id-jeva, pa se lista deli na delove
        List<Task<QuerySnapshot>> upiti = new ArrayList<>();
        for (int od = 0; od < jedinstveni.size(); od += MAX_ID_U_UPITU) {
            List<String> deo = jedinstveni.subList(od, Math.min(od + MAX_ID_U_UPITU, jedinstveni.size()));
            upiti.add(aktivni().whereIn(FieldPath.documentId(), deo).get());
        }

        Tasks.whenAllSuccess(upiti)
                .addOnSuccessListener(odgovori -> {
                    Map<String, Recept> poId = new HashMap<>();
                    for (Object odgovor : odgovori) {
                        for (Recept recept : ((QuerySnapshot) odgovor).toObjects(Recept.class)) {
                            poId.put(recept.getId(), recept);
                        }
                    }
                    List<Recept> poredjani = new ArrayList<>();
                    for (String id : jedinstveni) {
                        Recept recept = poId.get(id);
                        if (recept != null) {
                            poredjani.add(recept);
                        }
                    }
                    rezultat.setValue(poredjani);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje recepata po id-ju nije uspelo", e);
                    rezultat.setValue(Collections.emptyList());
                });
        return rezultat;
    }

    // Upis

    // Novi recept prijavljenog korisnika. Autor, njegovo korisnicko ime i region
    // popunjavaju se ovde, a broj recepata autora se povecava u istom upisu.
    // Za modifikaciju (sekcija 5) pozivalac postavlja originalId pre poziva.
    public void kreiraj(Recept recept, Callback<String> callback) {
        FirebaseUser korisnik = auth.getCurrentUser();
        if (korisnik == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        List<GreskaRecepta> greske = ValidacijaRecepta.proveri(recept, NamirnicaRepository.getInstance()::pronadjiPoId);
        if (!greske.isEmpty()) {
            callback.greska(new NeispravanReceptException(greske));
            return;
        }

        DocumentReference autorRef = db.collection(KORISNICI).document(korisnik.getUid());
        autorRef.get()
                .addOnSuccessListener(autor -> {
                    if (!autor.exists()) {
                        callback.greska(new IllegalStateException("Profil korisnika ne postoji"));
                        return;
                    }
                    pripremiZaUpis(recept);
                    recept.setAutorId(korisnik.getUid());
                    recept.setAutorKorisnickoIme(autor.getString("korisnickoIme"));
                    recept.setRegionAutora(autor.get("region", Lokacija.class));
                    recept.setProsecnaOcena(0);
                    recept.setBrojOcena(0);
                    recept.setObrisan(false);
                    // Server upisuje svoje vreme jer je polje oznaceno sa @ServerTimestamp
                    recept.setDatumKreiranja(null);

                    DocumentReference receptRef = db.collection(RECEPTI).document();
                    WriteBatch upis = db.batch();
                    upis.set(receptRef, recept);
                    upis.update(autorRef, "brojRecepata", FieldValue.increment(1));
                    upis.commit()
                            .addOnSuccessListener(v -> callback.uspeh(receptRef.getId()))
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Kreiranje recepta nije uspelo", e);
                                callback.greska(e);
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje autora nije uspelo", e);
                    callback.greska(e);
                });
    }

    // Izmena postojeceg recepta. Menjaju se samo polja iz POLJA_ZA_IZMENU;
    // autor, datum, ocena i veza ka originalu ostaju isti.
    public void izmeni(Recept recept, Callback<Void> callback) {
        List<GreskaRecepta> greske = ValidacijaRecepta.proveri(recept, NamirnicaRepository.getInstance()::pronadjiPoId);
        if (!greske.isEmpty()) {
            callback.greska(new NeispravanReceptException(greske));
            return;
        }
        pripremiZaUpis(recept);
        db.collection(RECEPTI).document(recept.getId())
                .set(recept, SetOptions.mergeFields(POLJA_ZA_IZMENU))
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Izmena recepta " + recept.getId() + " nije uspela", e);
                    callback.greska(e);
                });
    }

    // Logicko brisanje sopstvenog recepta; broj recepata autora se smanjuje u istom upisu.
    // Brisanje tudjeg recepta od strane administratora dolazi uz prijave (sekcija 9).
    public void obrisi(String receptId, Callback<Void> callback) {
        FirebaseUser korisnik = auth.getCurrentUser();
        if (korisnik == null) {
            callback.greska(new IllegalStateException("Korisnik nije prijavljen"));
            return;
        }
        WriteBatch upis = db.batch();
        upis.update(db.collection(RECEPTI).document(receptId), "obrisan", true);
        upis.update(db.collection(KORISNICI).document(korisnik.getUid()),
                "brojRecepata", FieldValue.increment(-1));
        upis.commit()
                .addOnSuccessListener(v -> callback.uspeh(null))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Brisanje recepta " + receptId + " nije uspelo", e);
                    callback.greska(e);
                });
    }

    // Administrator uklanja tudji recept kod prijava (sekcija 9.1, Ilija).
    // Broj recepata autora se smanjuje u istom upisu; pravila to traze.
    public void obrisiKaoAdministrator(String receptId, Callback<Void> callback) {
        DocumentReference receptRef = db.collection(RECEPTI).document(receptId);
        receptRef.get()
                .addOnSuccessListener(dokument -> {
                    String autorId = dokument.getString("autorId");
                    if (!dokument.exists() || autorId == null || Boolean.TRUE.equals(dokument.getBoolean("obrisan"))) {
                        callback.greska(new IllegalStateException("Recept " + receptId + " ne postoji ili je vec obrisan"));
                        return;
                    }
                    WriteBatch upis = db.batch();
                    upis.update(receptRef, "obrisan", true);
                    upis.update(db.collection(KORISNICI).document(autorId), "brojRecepata", FieldValue.increment(-1));
                    upis.commit()
                            .addOnSuccessListener(v -> callback.uspeh(null))
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Administrator nije obrisao recept " + receptId, e);
                                callback.greska(e);
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje recepta " + receptId + " nije uspelo", e);
                    callback.greska(e);
                });
    }

    // Pomocne metode

    // Upit nad receptima koji nisu obrisani; pravila pristupa traze ovaj uslov u svakom upitu.
    private Query aktivni() {
        return db.collection(RECEPTI).whereEqualTo("obrisan", false);
    }

    private LiveData<List<Recept>> ucitajListu(Query upit) {
        MutableLiveData<List<Recept>> rezultat = new MutableLiveData<>();
        upit.get()
                .addOnSuccessListener(odgovor -> rezultat.setValue(odgovor.toObjects(Recept.class)))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Citanje liste recepata nije uspelo", e);
                    rezultat.setValue(Collections.emptyList());
                });
        return rezultat;
    }

    // Sredjuje polja koja se izvode iz drugih pre upisa.
    private void pripremiZaUpis(Recept recept) {
        recept.setNaziv(recept.getNaziv().trim());
        String video = recept.getVideo();
        recept.setVideo(video == null || video.trim().isEmpty() ? null : video.trim());
        List<String> namirnicaIds = new ArrayList<>(new LinkedHashSet<>(izvuciNamirnice(recept.getSastojci())));
        recept.setNamirnicaIds(namirnicaIds);
    }

    private List<String> izvuciNamirnice(List<StavkaRecepta> sastojci) {
        List<String> ids = new ArrayList<>();
        for (StavkaRecepta stavka : sastojci) {
            ids.add(stavka.getNamirnicaId());
        }
        return ids;
    }
}
