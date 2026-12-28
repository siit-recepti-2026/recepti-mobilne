package rs.ac.uns.ftn.siit.recepti.ui.profil;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.repository.OmiljeniRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;

public class OmiljeniViewModel extends ViewModel {

    // null dok se ucitava ili ako citanje nije uspelo
    private final MediatorLiveData<List<KarticaRecepta>> recepti = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> greska = new MutableLiveData<>(false);

    public LiveData<List<KarticaRecepta>> getRecepti() { return recepti; }
    public LiveData<Boolean> getGreska() { return greska; }

    // Cita se pri svakom povratku na listu, jer je recept na detaljima mogao biti uklonjen iz omiljenih
    public void ucitaj() {
        greska.setValue(false);
        LiveData<List<String>> ids = OmiljeniRepository.getInstance().getOmiljeniIds();
        recepti.addSource(ids, lista -> {
            recepti.removeSource(ids);
            if (lista == null) {
                greska.setValue(true);
                return;
            }
            LiveData<List<Recept>> izvor = ReceptRepository.getInstance().getReceptiPoId(lista);
            recepti.addSource(izvor, nadjeni -> {
                recepti.removeSource(izvor);
                List<KarticaRecepta> kartice = new ArrayList<>();
                for (Recept r : nadjeni) {
                    kartice.add(KarticaRecepta.od(r));
                }
                recepti.setValue(kartice);
            });
        });
    }
}
