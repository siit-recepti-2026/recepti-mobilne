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

public class ResetLozinkeViewModel extends ViewModel {

    private final MutableLiveData<Greska> greskaEmaila = new MutableLiveData<>();
    private final MutableLiveData<Razlog> greska = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ucitavanje = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> poslat = new MutableLiveData<>(false);

    public LiveData<Greska> getGreskaEmaila() { return greskaEmaila; }
    public LiveData<Razlog> getGreska() { return greska; }
    public LiveData<Boolean> getUcitavanje() { return ucitavanje; }
    public LiveData<Boolean> getPoslat() { return poslat; }

    public void posalji(String email) {
        if (Boolean.TRUE.equals(ucitavanje.getValue())) {
            return;
        }
        Greska greskaUnosa = ValidacijaNaloga.proveriEmail(email);
        greskaEmaila.setValue(greskaUnosa);
        greska.setValue(null);
        if (greskaUnosa != null) {
            return;
        }

        ucitavanje.setValue(true);
        KorisnikRepository.getInstance().posaljiResetLozinke(email, new Callback<Void>() {
            @Override
            public void uspeh(Void rezultat) {
                ucitavanje.setValue(false);
                poslat.setValue(true);
            }

            @Override
            public void greska(Exception e) {
                ucitavanje.setValue(false);
                greska.setValue(e instanceof NalogException ? ((NalogException) e).getRazlog() : Razlog.NEPOZNATO);
            }
        });
    }
}
