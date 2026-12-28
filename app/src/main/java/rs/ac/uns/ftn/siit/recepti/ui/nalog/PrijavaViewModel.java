package rs.ac.uns.ftn.siit.recepti.ui.nalog;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class PrijavaViewModel extends ViewModel {

    public enum Aktivacija { POSLATA, VEC_POTVRDJEN }

    private final MutableLiveData<Boolean> identifikatorPrazan = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> lozinkaPrazna = new MutableLiveData<>(false);
    private final MutableLiveData<Razlog> greska = new MutableLiveData<>();
    private final MutableLiveData<Boolean> ucitavanje = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> nepotvrdjen = new MutableLiveData<>(false);
    private final MutableLiveData<Aktivacija> aktivacija = new MutableLiveData<>();
    private final MutableLiveData<Korisnik> prijavljen = new MutableLiveData<>();
    private final MutableLiveData<Boolean> resetPoslat = new MutableLiveData<>(false);

    public LiveData<Boolean> getIdentifikatorPrazan() { return identifikatorPrazan; }
    public LiveData<Boolean> getLozinkaPrazna() { return lozinkaPrazna; }
    public LiveData<Razlog> getGreska() { return greska; }
    public LiveData<Boolean> getUcitavanje() { return ucitavanje; }
    public LiveData<Boolean> getNepotvrdjen() { return nepotvrdjen; }
    public LiveData<Aktivacija> getAktivacija() { return aktivacija; }
    public LiveData<Korisnik> getPrijavljen() { return prijavljen; }
    public LiveData<Boolean> getResetPoslat() { return resetPoslat; }

    public void resetPoslat() {
        greska.setValue(null);
        resetPoslat.setValue(true);
    }

    public void prijavi(String identifikator, String lozinka) {
        if (Boolean.TRUE.equals(ucitavanje.getValue())) {
            return;
        }
        // Na prijavi se ne proveravaju pravila za lozinku: to je posao registracije
        boolean bezImena = identifikator.trim().isEmpty();
        boolean bezLozinke = lozinka.isEmpty();
        identifikatorPrazan.setValue(bezImena);
        lozinkaPrazna.setValue(bezLozinke);
        greska.setValue(null);
        resetPoslat.setValue(false);
        if (bezImena || bezLozinke) {
            return;
        }

        ucitavanje.setValue(true);
        KorisnikRepository.getInstance().prijavi(identifikator, lozinka, new Callback<Korisnik>() {
            @Override
            public void uspeh(Korisnik korisnik) {
                ucitavanje.setValue(false);
                prijavljen.setValue(korisnik);
            }

            @Override
            public void greska(Exception e) {
                ucitavanje.setValue(false);
                Razlog razlog = razlog(e);
                if (razlog == Razlog.EMAIL_NIJE_POTVRDJEN) {
                    aktivacija.setValue(null);
                    nepotvrdjen.setValue(true);
                } else {
                    greska.setValue(razlog);
                }
            }
        });
    }

    public void posaljiAktivacijuPonovo(String identifikator, String lozinka) {
        if (Boolean.TRUE.equals(ucitavanje.getValue())) {
            return;
        }
        ucitavanje.setValue(true);
        greska.setValue(null);
        KorisnikRepository.getInstance().posaljiAktivacijuPonovo(identifikator, lozinka, new Callback<Boolean>() {
            @Override
            public void uspeh(Boolean poslata) {
                ucitavanje.setValue(false);
                aktivacija.setValue(poslata ? Aktivacija.POSLATA : Aktivacija.VEC_POTVRDJEN);
            }

            @Override
            public void greska(Exception e) {
                ucitavanje.setValue(false);
                greska.setValue(razlog(e));
            }
        });
    }

    public void nazadNaPrijavu() {
        nepotvrdjen.setValue(false);
        aktivacija.setValue(null);
        greska.setValue(null);
    }

    // Da se posle okretanja ekrana prijava ne javi jos jednom
    public void prijavaObradjena() {
        prijavljen.setValue(null);
    }

    private static Razlog razlog(Exception e) {
        return e instanceof NalogException ? ((NalogException) e).getRazlog() : Razlog.NEPOZNATO;
    }
}
