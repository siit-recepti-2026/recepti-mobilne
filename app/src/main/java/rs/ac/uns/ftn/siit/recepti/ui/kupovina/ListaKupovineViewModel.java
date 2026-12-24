package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.repository.ListaKupovineRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;

public class ListaKupovineViewModel extends AndroidViewModel {

    private final ListaKupovineRepository repository = ListaKupovineRepository.getInstance();
    private final String korisnikId;
    private LiveData<ListaKupovine> lista;

    public ListaKupovineViewModel(@NonNull Application application) {
        super(application);
        korisnikId = SesijaKorisnika.getInstance(application).getKorisnikId();
    }

    public LiveData<ListaKupovine> getLista(String listaId) {
        if (lista == null) {
            // Neprijavljenog korisnika MainActivity salje na prijavu
            lista = korisnikId == null
                    ? new MutableLiveData<>()
                    : repository.getLista(korisnikId, listaId);
        }
        return lista;
    }

    public LiveData<List<Namirnica>> getNamirnice() {
        return NamirnicaRepository.getInstance().getSveNamirnice();
    }

    // Nova stavka se dodaje na kraj, a postojeca se zamenjuje na istom mestu.
    public void sacuvaj(StavkaKupovine stavka) {
        List<StavkaKupovine> stavke = trenutneStavke();
        if (stavka.getId() == null) {
            stavka.setId(UUID.randomUUID().toString());
            stavke.add(stavka);
        } else {
            stavke.replaceAll(s -> s.getId().equals(stavka.getId()) ? stavka : s);
        }
        upisi(stavke);
    }

    public void obrisi(StavkaKupovine stavka) {
        List<StavkaKupovine> stavke = trenutneStavke();
        stavke.removeIf(s -> s.getId().equals(stavka.getId()));
        upisi(stavke);
    }

    public void oznaciSveKaoKupljeno() {
        List<StavkaKupovine> stavke = trenutneStavke();
        for (StavkaKupovine stavka : stavke) {
            stavka.setKupljeno(true);
        }
        upisi(stavke);
    }

    private List<StavkaKupovine> trenutneStavke() {
        ListaKupovine trenutna = lista.getValue();
        return trenutna == null ? new ArrayList<>() : trenutna.getStavke();
    }

    private void upisi(List<StavkaKupovine> stavke) {
        ListaKupovine trenutna = lista.getValue();
        if (trenutna != null) {
            repository.sacuvajStavke(korisnikId, trenutna.getId(), stavke);
        }
    }
}