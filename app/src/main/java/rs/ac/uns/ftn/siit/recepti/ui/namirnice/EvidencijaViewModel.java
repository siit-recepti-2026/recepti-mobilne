package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.annotation.Nullable;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.repository.EvidencijaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.SkeniranaStavka;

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

    public LiveData<List<Namirnica>> getNamirnice() {
        return NamirnicaRepository.getInstance().getSveNamirnice();
    }

    public void sacuvaj(StavkaEvidencije stavka) {
        repository.sacuvaj(korisnikId, stavka);
    }

    // Ako proizvod sa istim bar-kodom vec postoji, povecava se njegova kolicina.
    // Vraca false ako jedinice ne mogu da se saberu.
    public boolean dodajSkenirano(StavkaEvidencije skenirana, int komada) {
        SkeniranaStavka.pomnozi(skenirana, komada);
        StavkaEvidencije postojeca = pronadjiPoBarkodu(skenirana.getBarkod());
        if (postojeca == null) {
            sacuvaj(skenirana);
            return true;
        }
        if (!SkeniranaStavka.dodaj(postojeca, skenirana)) {
            return false;
        }
        sacuvaj(postojeca);
        return true;
    }

    @Nullable
    public StavkaEvidencije pronadjiPoBarkodu(String barkod) {
        List<StavkaEvidencije> stavke = evidencija.getValue();
        if (stavke != null) {
            for (StavkaEvidencije stavka : stavke) {
                if (barkod.equals(stavka.getBarkod())) {
                    return stavka;
                }
            }
        }
        return null;
    }

    @Nullable
    public Namirnica pronadjiNamirnicuPoBarkodu(String barkod) {
        return NamirnicaRepository.getInstance().pronadjiPoBarkodu(barkod);
    }

    public void obrisi(StavkaEvidencije stavka) {
        repository.obrisi(korisnikId, stavka.getId());
    }
}