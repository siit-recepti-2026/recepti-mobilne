package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.repository.EvidencijaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.domain.DostupnostNamirnica;
import rs.ac.uns.ftn.siit.recepti.domain.FilterNamirnica;
import rs.ac.uns.ftn.siit.recepti.domain.FilterRecepata;
import rs.ac.uns.ftn.siit.recepti.domain.PretragaRecepata;

// Pamti recepte, upisan naziv i filtere, i od njih pravi rezultate.
public class PretragaViewModel extends AndroidViewModel {

    private final NamirnicaRepository namirnice = NamirnicaRepository.getInstance();
    private final SesijaKorisnika sesija;
    private final MediatorLiveData<List<KarticaRecepta>> rezultati = new MediatorLiveData<>();
    private final MutableLiveData<FilterRecepata> filter = new MutableLiveData<>(new FilterRecepata());
    private List<Recept> recepti;
    private String upit = "";

    // null kada se ne pretrazuje po dostupnim namirnicama
    private FilterNamirnica filterNamirnica;
    private LiveData<List<StavkaEvidencije>> evidencija;
    private String korisnikId;
    private Map<String, List<String>> nedostaje = Collections.emptyMap();

    public PretragaViewModel(@NonNull Application application) {
        super(application);
        sesija = SesijaKorisnika.getInstance(application);
        // Alergeni zavise od namirnica, koje mogu da stignu i posle recepata
        rezultati.addSource(namirnice.getSveNamirnice(), sve -> osvezi());
        rezultati.addSource(sesija.getStanje(), stanje -> pratiEvidenciju());
    }

    public LiveData<List<KarticaRecepta>> getRezultati() {
        return rezultati;
    }

    // Za svaki rezultat (id recepta) nazivi namirnica koje nedostaju.
    public Map<String, List<String>> getNedostaje() {
        return nedostaje;
    }

    public LiveData<FilterRecepata> getFilter() {
        return filter;
    }

    @Nullable
    public FilterNamirnica getFilterNamirnica() {
        return filterNamirnica;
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

    public void primeniNamirnice(FilterNamirnica noviFilter) {
        filterNamirnica = noviFilter;
        osvezi();
    }

    public void ponisti() {
        filterNamirnica = null;
        primeni(new FilterRecepata());
    }

    // Namirnice koje korisnik trenutno ima, ili null ako se po njima ne pretrazuje.
    @Nullable
    public Set<String> getDostupne() {
        if (filterNamirnica == null) {
            return null;
        }
        if (!filterNamirnica.isIzEvidencije()) {
            return filterNamirnica.getIzabrane();
        }
        if (evidencija == null || evidencija.getValue() == null) {
            return Collections.emptySet();
        }
        return DostupnostNamirnica.izEvidencije(evidencija.getValue(), LocalDate.now());
    }

    // Posle prijave ili odjave prati se evidencija drugog korisnika.
    private void pratiEvidenciju() {
        String noviKorisnik = sesija.getKorisnikId();
        if (Objects.equals(noviKorisnik, korisnikId)) {
            return;
        }
        korisnikId = noviKorisnik;
        if (evidencija != null) {
            rezultati.removeSource(evidencija);
            evidencija = null;
        }
        if (filterNamirnica != null && filterNamirnica.isIzEvidencije()) {
            filterNamirnica = null;
        }
        if (korisnikId != null) {
            evidencija = EvidencijaRepository.getInstance(getApplication()).getEvidencija(korisnikId);
            rezultati.addSource(evidencija, stavke -> osvezi());
        }
        osvezi();
    }

    private void osvezi() {
        if (recepti == null) {
            return;
        }
        List<Recept> pronadjeni = PretragaRecepata.filtriraj(recepti, upit, filter.getValue(),
                namirnice::pronadjiPoId);
        nedostaje = new HashMap<>();
        Set<String> dostupne = getDostupne();
        if (dostupne != null) {
            Map<Recept, List<String>> moguci = DostupnostNamirnica.nadji(pronadjeni, dostupne,
                    filterNamirnica.getNajviseNedostaje());
            pronadjeni = new ArrayList<>(moguci.keySet());
            for (Recept recept : pronadjeni) {
                nedostaje.put(recept.getId(), moguci.get(recept));
            }
        }

        List<KarticaRecepta> kartice = new ArrayList<>();
        for (Recept recept : pronadjeni) {
            kartice.add(KarticaRecepta.od(recept));
        }
        rezultati.setValue(kartice);
    }
}