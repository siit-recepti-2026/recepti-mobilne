package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;
import rs.ac.uns.ftn.siit.recepti.domain.FilterRecepata;
import rs.ac.uns.ftn.siit.recepti.domain.PretragaRecepata;

// Pamti recepte, upisan naziv i filtere, i od njih pravi rezultate.
public class PretragaViewModel extends ViewModel {

    private final NamirnicaRepository namirnice = NamirnicaRepository.getInstance();
    private final MediatorLiveData<List<KarticaRecepta>> rezultati = new MediatorLiveData<>();
    private final MutableLiveData<FilterRecepata> filter = new MutableLiveData<>(new FilterRecepata());
    private List<Recept> recepti;
    private String upit = "";

    public PretragaViewModel() {
        // Alergeni zavise od namirnica, koje mogu da stignu i posle recepata
        rezultati.addSource(namirnice.getSveNamirnice(), sve -> osvezi());
    }

    public LiveData<List<KarticaRecepta>> getRezultati() {
        return rezultati;
    }

    public LiveData<FilterRecepata> getFilter() {
        return filter;
    }

    public boolean imaRecepata() {
        return recepti != null && !recepti.isEmpty();
    }

    // Cita se pri svakom otvaranju ekrana, jer je recept u medjuvremenu mogao da se doda ili obrise.
    public void ucitaj() {
        LiveData<List<Recept>> izvor = ReceptRepository.getInstance().getAktivniRecepti();
        rezultati.addSource(izvor, procitani -> {
            rezultati.removeSource(izvor);
            recepti = procitani;
            osvezi();
        });
    }

    public void pretrazi(String noviUpit) {
        upit = noviUpit;
        osvezi();
    }

    public void primeni(FilterRecepata noviFilter) {
        filter.setValue(noviFilter);
        osvezi();
    }

    private void osvezi() {
        if (recepti == null) {
            return;
        }
        List<KarticaRecepta> kartice = new ArrayList<>();
        for (Recept recept : PretragaRecepata.filtriraj(recepti, upit, filter.getValue(),
                namirnice::pronadjiPoId)) {
            kartice.add(KarticaRecepta.od(recept));
        }
        rezultati.setValue(kartice);
    }
}