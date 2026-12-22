package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.PretragaNamirnica;

public class IzborNamirniceViewModel extends ViewModel {

    private final LiveData<List<Namirnica>> sveNamirnice =
            NamirnicaRepository.getInstance().getSveNamirnice();
    private final MutableLiveData<List<Namirnica>> prikazaneNamirnice = new MutableLiveData<>();
    private final Observer<List<Namirnica>> posmatrac = namirnice -> osvezi();
    private String upit = "";

    public IzborNamirniceViewModel() {
        sveNamirnice.observeForever(posmatrac);
    }

    public LiveData<List<Namirnica>> getPrikazaneNamirnice() {
        return prikazaneNamirnice;
    }

    public void pretrazi(String noviUpit) {
        upit = noviUpit;
        osvezi();
    }

    private void osvezi() {
        List<Namirnica> sve = sveNamirnice.getValue();
        if (sve != null) {
            prikazaneNamirnice.setValue(PretragaNamirnica.filtriraj(sve, upit));
        }
    }

    @Override
    protected void onCleared() {
        sveNamirnice.removeObserver(posmatrac);
    }
}