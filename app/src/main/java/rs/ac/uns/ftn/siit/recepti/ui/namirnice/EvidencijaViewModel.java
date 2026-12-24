package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.repository.EvidencijaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;

public class EvidencijaViewModel extends AndroidViewModel {

    private final EvidencijaRepository repository;
    private final String korisnikId;
    private final LiveData<List<StavkaEvidencije>> evidencija;

    public EvidencijaViewModel(@NonNull Application application) {
        super(application);
        repository = EvidencijaRepository.getInstance(application);
        korisnikId = SesijaKorisnika.getInstance(application).getKorisnikId();
        // Neprijavljenog korisnika MainActivity salje na prijavu, pa za njega nema sta da se ucita.
        evidencija = korisnikId == null
                ? new MutableLiveData<>()
                : repository.getEvidencija(korisnikId);
    }

    public LiveData<List<StavkaEvidencije>> getEvidencija() {
        return evidencija;
    }

    public void sacuvaj(StavkaEvidencije stavka) {
        repository.sacuvaj(korisnikId, stavka);
    }

    public void obrisi(StavkaEvidencije stavka) {
        repository.obrisi(korisnikId, stavka.getId());
    }
}