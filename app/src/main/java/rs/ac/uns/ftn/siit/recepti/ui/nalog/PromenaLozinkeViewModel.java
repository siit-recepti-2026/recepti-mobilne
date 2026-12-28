package rs.ac.uns.ftn.siit.recepti.ui.nalog;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga.Greska;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class PromenaLozinkeViewModel extends ViewModel {

    public static class GreskePolja {
        public final Greska stara;
        public final Greska nova;
        public final Greska ponovljena;

        GreskePolja(Greska stara, Greska nova, Greska ponovljena) {
            this.stara = stara;
            this.nova = nova;
            this.ponovljena = ponovljena;
        }

        boolean imaGresaka() {
            return stara != null || nova != null || ponovljena != null;
        }
    }

    private final MutableLiveData<GreskePolja> greskePolja = new MutableLiveData<>();
    private final MutableLiveData<Razlog> greska = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ucitavanje = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> promenjena = new MutableLiveData<>(false);

    public LiveData<GreskePolja> getGreskePolja() { return greskePolja; }
    public LiveData<Razlog> getGreska() { return greska; }
    public LiveData<Boolean> getUcitavanje() { return ucitavanje; }
    public LiveData<Boolean> getPromenjena() { return promenjena; }

    public void promeni(String stara, String nova, String ponovljena) {
        if (Boolean.TRUE.equals(ucitavanje.getValue())) {
            return;
        }
        GreskePolja greske = new GreskePolja(
                stara.isEmpty() ? Greska.OBAVEZNO : null,
                ValidacijaNaloga.proveriNovuLozinku(stara, nova),
                ValidacijaNaloga.proveriPonovljenuLozinku(nova, ponovljena));
        greskePolja.setValue(greske);
        greska.setValue(null);
        if (greske.imaGresaka()) {
            return;
        }

        ucitavanje.setValue(true);
        KorisnikRepository.getInstance().promeniLozinku(stara, nova, new Callback<Void>() {
            @Override
            public void uspeh(Void rezultat) {
                ucitavanje.setValue(false);
                promenjena.setValue(true);
            }

            @Override
            public void greska(Exception e) {
                ucitavanje.setValue(false);
                greska.setValue(e instanceof NalogException ? ((NalogException) e).getRazlog() : Razlog.NEPOZNATO);
            }
        });
    }
}
