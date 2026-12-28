package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.ArrayList;

import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.repository.ListaKupovineRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.DodavanjeNaListu;

public class ListeKupovineViewModel extends AndroidViewModel {

    private final ListaKupovineRepository repository = ListaKupovineRepository.getInstance();
    private final String korisnikId;
    private final LiveData<List<ListaKupovine>> aktivne;
    private final LiveData<List<ListaKupovine>> arhivirane;
    // Koja kartica je otvorena; pamti se ovde da bi ostala ista posle okretanja telefona
    private boolean arhiva;

    public ListeKupovineViewModel(@NonNull Application application) {
        super(application);
        korisnikId = SesijaKorisnika.getInstance(application).getKorisnikId();
        // Neprijavljenog korisnika MainActivity salje na prijavu, pa za njega nema sta da se ucita.
        aktivne = korisnikId == null ? new MutableLiveData<>() : repository.getAktivne(korisnikId);
        arhivirane = korisnikId == null
                ? new MutableLiveData<>()
                : repository.getArhivirane(korisnikId);
    }

    public LiveData<List<ListaKupovine>> getAktivne() {
        return aktivne;
    }

    public LiveData<List<ListaKupovine>> getArhivirane() {
        return arhivirane;
    }

    public boolean isArhiva() {
        return arhiva;
    }

    public void setArhiva(boolean arhiva) {
        this.arhiva = arhiva;
    }

    public void sacuvaj(ListaKupovine lista) {
        if (lista.getId() == null) {
            repository.kreiraj(korisnikId, lista);
        } else {
            repository.izmeni(korisnikId, lista);
        }
    }

    // Dodaje sastojke recepta na postojecu listu.
    // Vraca id liste, ili null ako na njoj nema mesta za toliko namirnica.
    @Nullable
    public String dodajSastojke(ListaKupovine lista, List<StavkaRecepta> sastojci) {
        List<StavkaKupovine> stavke = new ArrayList<>();
        for (StavkaKupovine stavka : lista.getStavke()) {
            stavke.add(stavka.kopija());
        }
        DodavanjeNaListu.dodaj(stavke, sastojci);
        if (stavke.size() > DodavanjeNaListu.NAJVISE_STAVKI) {
            return null;
        }
        repository.sacuvajStavke(korisnikId, lista.getId(), stavke, lista.isArhivirana());
        return lista.getId();
    }

    // Pravi novu listu od sastojaka recepta i vraca njen id.
    public String napraviOdSastojaka(String naziv, List<StavkaRecepta> sastojci) {
        ListaKupovine nova = new ListaKupovine();
        nova.setNaziv(naziv);
        DodavanjeNaListu.dodaj(nova.getStavke(), sastojci);
        return repository.kreiraj(korisnikId, nova);
    }

    public void obrisi(ListaKupovine lista) {
        repository.obrisi(korisnikId, lista.getId());
    }
}