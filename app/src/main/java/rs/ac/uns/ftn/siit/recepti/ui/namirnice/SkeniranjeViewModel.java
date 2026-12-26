package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import rs.ac.uns.ftn.siit.recepti.data.model.SkeniranProizvod;
import rs.ac.uns.ftn.siit.recepti.data.repository.ProizvodRepository;

// Pamti skenirani proizvod dok korisnik ne izabere kojoj namirnici pripada.
public class SkeniranjeViewModel extends ViewModel {

    private final ProizvodRepository repository = ProizvodRepository.getInstance();
    private final MutableLiveData<Boolean> traziSe = new MutableLiveData<>(false);
    private final MutableLiveData<SkeniranProizvod> rezultat = new MutableLiveData<>();
    private SkeniranProizvod naCekanju;

    public LiveData<Boolean> getTraziSe() {
        return traziSe;
    }

    public LiveData<SkeniranProizvod> getRezultat() {
        return rezultat;
    }

    public void pronadji(String barkod) {
        naCekanju = null;
        traziSe.setValue(true);
        repository.pronadji(barkod, proizvod -> {
            traziSe.setValue(false);
            rezultat.setValue(proizvod);
        });
    }

    // Rezultat se obradjuje jednom, da se posle okretanja telefona ne bi ponovo otvorio prozor.
    public void rezultatObradjen() {
        rezultat.setValue(null);
    }

    public void sacekajIzbor(SkeniranProizvod proizvod) {
        naCekanju = proizvod;
    }

    // Vraca null ako namirnica nije birana zbog skeniranja.
    public SkeniranProizvod preuzmiNaCekanju() {
        SkeniranProizvod proizvod = naCekanju;
        naCekanju = null;
        return proizvod;
    }
}