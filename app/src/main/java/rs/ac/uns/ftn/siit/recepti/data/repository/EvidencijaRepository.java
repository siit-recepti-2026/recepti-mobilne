package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rs.ac.uns.ftn.siit.recepti.data.local.EvidencijaDao;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;

// Evidencija namirnica. Sve izmene se prvo upisuju u lokalnu bazu, pa radi i bez interneta.
public class EvidencijaRepository {

    private static EvidencijaRepository instanca;

    private final EvidencijaDao dao;
    private final ExecutorService pozadina = Executors.newSingleThreadExecutor();
    private final Map<String, MutableLiveData<List<StavkaEvidencije>>> evidencije =
            new ConcurrentHashMap<>();

    private EvidencijaRepository(Context context) {
        dao = new EvidencijaDao(context.getApplicationContext());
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

    // Koristi se i za novu i za izmenjenu stavku.
    public void sacuvaj(String korisnikId, StavkaEvidencije stavka) {
        if (stavka.getId() == null) {
            stavka.setId(UUID.randomUUID().toString());
        }
        stavka.setIzmenjeno(System.currentTimeMillis());
        pozadina.execute(() -> {
            dao.sacuvaj(korisnikId, stavka);
            osvezi(korisnikId);
        });
    }

    public void obrisi(String korisnikId, String stavkaId) {
        pozadina.execute(() -> {
            dao.obrisi(korisnikId, stavkaId, System.currentTimeMillis());
            osvezi(korisnikId);
        });
    }

    private void osvezi(String korisnikId) {
        evidencijaKorisnika(korisnikId).postValue(dao.ucitaj(korisnikId));
    }

    private MutableLiveData<List<StavkaEvidencije>> evidencijaKorisnika(String korisnikId) {
        return evidencije.computeIfAbsent(korisnikId, id -> new MutableLiveData<>());
    }
}