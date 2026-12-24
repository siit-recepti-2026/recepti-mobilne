package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rs.ac.uns.ftn.siit.recepti.data.local.EvidencijaDao;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.sync.EvidencijaWorker;
import rs.ac.uns.ftn.siit.recepti.data.sync.RokTrajanjaWorker;

// Evidencija namirnica. Sve izmene se prvo upisuju u lokalnu bazu, pa radi i bez interneta.
// EvidencijaWorker ih zatim salje u Firestore, u korisnici/{uid}/evidencija.
public class EvidencijaRepository {

    private static EvidencijaRepository instanca;

    private final Context context;
    private final EvidencijaDao dao;
    private final ExecutorService pozadina = Executors.newSingleThreadExecutor();
    private final Map<String, MutableLiveData<List<StavkaEvidencije>>> evidencije =
            new ConcurrentHashMap<>();

    private EvidencijaRepository(Context context) {
        this.context = context.getApplicationContext();
        dao = new EvidencijaDao(this.context);
    }

    public static synchronized EvidencijaRepository getInstance(Context context) {
        if (instanca == null) {
            instanca = new EvidencijaRepository(context);
        }
        return instanca;
    }

    public LiveData<List<StavkaEvidencije>> getEvidencija(String korisnikId) {
        pozadina.execute(() -> osvezi(korisnikId));
        return evidencijaKorisnika(korisnikId);
    }

    // Direktno citanje iz baze, za poslove u pozadini. Ekrani koriste getEvidencija.
    public List<StavkaEvidencije> ucitaj(String korisnikId) {
        return dao.ucitaj(korisnikId);
    }

    // Koristi se i za novu i za izmenjenu stavku.
    public void sacuvaj(String korisnikId, StavkaEvidencije stavka) {
        if (stavka.getId() == null) {
            stavka.setId(UUID.randomUUID().toString());
        }
        stavka.setIzmenjeno(System.currentTimeMillis());
        pozadina.execute(() -> {
            dao.sacuvaj(korisnikId, stavka);
            osvezi(korisnikId);
            EvidencijaWorker.zakazi(context, korisnikId);
            RokTrajanjaWorker.zakazi(context, korisnikId);
        });
    }

    public void obrisi(String korisnikId, String stavkaId) {
        pozadina.execute(() -> {
            dao.obrisi(korisnikId, stavkaId, System.currentTimeMillis());
            osvezi(korisnikId);
            EvidencijaWorker.zakazi(context, korisnikId);
        });
    }

    // Poziva je samo EvidencijaWorker, van glavne niti. Baca izuzetak ako veza pukne.
    public void sinhronizuj(String korisnikId) throws ExecutionException, InterruptedException {
        CollectionReference kolekcija = FirebaseFirestore.getInstance()
                .collection("korisnici").document(korisnikId).collection("evidencija");

        for (StavkaEvidencije stavka : dao.ucitajNeposlate(korisnikId)) {
            posalji(kolekcija.document(stavka.getId()), stavka);
            dao.oznaciPoslatu(korisnikId, stavka);
        }

        QuerySnapshot saServera = Tasks.await(kolekcija.get(Source.SERVER));
        for (StavkaEvidencije stavka : saServera.toObjects(StavkaEvidencije.class)) {
            dao.primi(korisnikId, stavka);
        }
        osvezi(korisnikId);
    }

    // Na serveru ostaje novija izmena. Id dokumenta je id stavke, pa ponovno slanje ne pravi duplikat.
    private void posalji(DocumentReference dokument, StavkaEvidencije stavka)
            throws ExecutionException, InterruptedException {
        Tasks.await(FirebaseFirestore.getInstance().runTransaction(transakcija -> {
            Long naServeru = transakcija.get(dokument).getLong("izmenjeno");
            if (naServeru == null || naServeru < stavka.getIzmenjeno()) {
                transakcija.set(dokument, stavka);
            }
            return null;
        }));
    }

    private void osvezi(String korisnikId) {
        evidencijaKorisnika(korisnikId).postValue(dao.ucitaj(korisnikId));
    }

    private MutableLiveData<List<StavkaEvidencije>> evidencijaKorisnika(String korisnikId) {
        return evidencije.computeIfAbsent(korisnikId, id -> new MutableLiveData<>());
    }
}