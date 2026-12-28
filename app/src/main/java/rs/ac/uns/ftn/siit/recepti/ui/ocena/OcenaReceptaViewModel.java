package rs.ac.uns.ftn.siit.recepti.ui.ocena;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Objects;

import rs.ac.uns.ftn.siit.recepti.data.model.StanjeSesije;
import rs.ac.uns.ftn.siit.recepti.data.repository.OcenaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.domain.ProsekOcena;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Pamti ocenu prijavljenog korisnika i upisuje novu.
public class OcenaReceptaViewModel extends AndroidViewModel {

    public enum Cuvanje { U_TOKU, USPELO, NEUSPELO }

    private final OcenaRepository repository = OcenaRepository.getInstance();
    private final SesijaKorisnika sesija;
    private final MediatorLiveData<Integer> mojaOcena = new MediatorLiveData<>();
    private final MutableLiveData<Cuvanje> cuvanje = new MutableLiveData<>();
    private String receptId;
    private String korisnikId;
    private LiveData<Integer> izvorOcene;
    private ProsekOcena noviProsek;

    public OcenaReceptaViewModel(@NonNull Application application) {
        super(application);
        sesija = SesijaKorisnika.getInstance(application);
    }

    public void postavi(String receptId) {
        if (this.receptId == null) {
            this.receptId = receptId;
            // Gost moze da se prijavi pa da se vrati na recept, i tada treba ucitati njegovu ocenu
            mojaOcena.addSource(sesija.getStanje(), this::promenjenaSesija);
        }
    }

    private void promenjenaSesija(StanjeSesije stanje) {
        String noviKorisnik = sesija.getKorisnikId();
        if (izvorOcene != null && Objects.equals(noviKorisnik, korisnikId)) {
            return;
        }
        if (izvorOcene != null) {
            mojaOcena.removeSource(izvorOcene);
        }
        korisnikId = noviKorisnik;
        izvorOcene = korisnikId == null
                ? new MutableLiveData<>(0)
                : repository.getMojaOcena(receptId, korisnikId);
        mojaOcena.addSource(izvorOcene, mojaOcena::setValue);
    }

    // 0 ako recept nije ocenjen ili ako korisnik nije prijavljen
    public LiveData<Integer> getMojaOcena() {
        return mojaOcena;
    }

    // null za gosta
    @Nullable
    public String getKorisnikId() {
        return sesija.getKorisnikId();
    }

    public LiveData<Cuvanje> getCuvanje() {
        return cuvanje;
    }

    // Prosek posle poslednje sacuvane ocene
    public ProsekOcena getNoviProsek() {
        return noviProsek;
    }

    public void oceni(int ocena) {
        if (cuvanje.getValue() == Cuvanje.U_TOKU || sesija.getKorisnikId() == null) {
            return;
        }
        cuvanje.setValue(Cuvanje.U_TOKU);
        repository.oceni(receptId, sesija.getKorisnikId(), ocena, new Callback<ProsekOcena>() {
            @Override
            public void uspeh(ProsekOcena prosek) {
                noviProsek = prosek;
                mojaOcena.setValue(ocena);
                cuvanje.setValue(Cuvanje.USPELO);
            }

            @Override
            public void greska(Exception e) {
                cuvanje.setValue(Cuvanje.NEUSPELO);
            }
        });
    }

    public void porukaPrikazana() {
        cuvanje.setValue(null);
    }
}