package rs.ac.uns.ftn.siit.recepti.ui.nalog;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga.Greska;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class RegistracijaViewModel extends ViewModel {

    public static class GreskePolja {
        public final Greska korisnickoIme;
        public final Greska email;
        public final Greska lozinka;
        public final Greska ponovljenaLozinka;

        GreskePolja(Greska korisnickoIme, Greska email, Greska lozinka, Greska ponovljenaLozinka) {
            this.korisnickoIme = korisnickoIme;
            this.email = email;
            this.lozinka = lozinka;
            this.ponovljenaLozinka = ponovljenaLozinka;
        }

        boolean imaGresaka() {
            return korisnickoIme != null || email != null || lozinka != null || ponovljenaLozinka != null;
        }
    }

    private final MutableLiveData<GreskePolja> greskePolja = new MutableLiveData<>();
    private final MutableLiveData<NalogException.Razlog> greska = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ucitavanje = new MutableLiveData<>(false);
    private final MutableLiveData<String> poslatNaEmail = new MutableLiveData<>();

    public LiveData<GreskePolja> getGreskePolja() { return greskePolja; }
    public LiveData<NalogException.Razlog> getGreska() { return greska; }
    public LiveData<Boolean> getUcitavanje() { return ucitavanje; }
    public LiveData<String> getPoslatNaEmail() { return poslatNaEmail; }

    public void registruj(String korisnickoIme, String email, String lozinka, String ponovljenaLozinka) {
        if (Boolean.TRUE.equals(ucitavanje.getValue())) {
            return;
        }
        GreskePolja greske = new GreskePolja(
                ValidacijaNaloga.proveriKorisnickoIme(korisnickoIme),
                ValidacijaNaloga.proveriEmail(email),
                ValidacijaNaloga.proveriLozinku(lozinka),
                ValidacijaNaloga.proveriPonovljenuLozinku(lozinka, ponovljenaLozinka));
        greskePolja.setValue(greske);
        greska.setValue(null);
        if (greske.imaGresaka()) {
            return;
        }

        ucitavanje.setValue(true);
        KorisnikRepository.getInstance().registruj(korisnickoIme, email, lozinka, new Callback<String>() {
            @Override
            public void uspeh(String email) {
                ucitavanje.setValue(false);
                poslatNaEmail.setValue(email);
            }

            @Override
            public void greska(Exception e) {
                ucitavanje.setValue(false);
                greska.setValue(e instanceof NalogException
                        ? ((NalogException) e).getRazlog() : NalogException.Razlog.NEPOZNATO);
            }
        });
    }
}
