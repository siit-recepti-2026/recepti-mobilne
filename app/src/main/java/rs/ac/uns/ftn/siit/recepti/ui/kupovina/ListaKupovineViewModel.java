package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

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
    // Kako su stavke izgledale pre poslednjeg arhiviranja, za dugme "Ponisti"
    private List<StavkaKupovine> preArhiviranja;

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
        promeni(stavke -> {
            if (stavka.getId() == null) {
                stavka.setId(UUID.randomUUID().toString());
                stavke.add(stavka);
            } else {
                stavke.replaceAll(s -> s.getId().equals(stavka.getId()) ? stavka : s);
            }
        });
    }

    // Naredne tri metode vracaju true ako je lista zbog promene arhivirana.

    public boolean obrisi(StavkaKupovine stavka) {
        return promeni(stavke -> stavke.removeIf(s -> s.getId().equals(stavka.getId())));
    }

    public boolean oznaci(StavkaKupovine stavka, boolean kupljeno) {
        return promeni(stavke -> {
            for (StavkaKupovine s : stavke) {
                if (s.getId().equals(stavka.getId())) {
                    s.setKupljeno(kupljeno);
                }
            }
        });
    }

    public boolean oznaciSveKaoKupljeno() {
        return promeni(stavke -> stavke.forEach(s -> s.setKupljeno(true)));
    }

    // Rucno arhiviranje, i kada nije sve kupljeno.
    public void arhiviraj() {
        ListaKupovine trenutna = lista.getValue();
        if (trenutna != null) {
            preArhiviranja = kopije(trenutna.getStavke());
            upisi(trenutna, trenutna.getStavke(), true);
        }
    }

    // Vraca i listu i oznake "kupljeno" na stanje pre arhiviranja.
    // Ako je lista u medjuvremenu ponovo aktivirana, ne radi nista, da ne bi obrisao nove izmene.
    public void ponistiArhiviranje() {
        ListaKupovine trenutna = lista.getValue();
        if (trenutna != null && trenutna.isArhivirana() && preArhiviranja != null) {
            upisi(trenutna, preArhiviranja, false);
        }
    }

    public void aktivirajPonovo() {
        ListaKupovine trenutna = lista.getValue();
        if (trenutna != null) {
            upisi(trenutna, trenutna.getStavke(), false);
        }
    }

    // Pravi aktivnu listu sa istim namirnicama, od kojih nijedna nije kupljena. Vraca njen id.
    public String napraviNovuOdOve() {
        ListaKupovine stara = lista.getValue();
        if (stara == null) {
            return null;
        }
        List<StavkaKupovine> stavke = kopije(stara.getStavke());
        for (StavkaKupovine stavka : stavke) {
            stavka.setId(UUID.randomUUID().toString());
            stavka.setKupljeno(false);
        }
        ListaKupovine nova = new ListaKupovine();
        nova.setNaziv(stara.getNaziv());
        nova.setTrajna(stara.isTrajna());
        nova.setStavke(stavke);
        return repository.kreiraj(korisnikId, nova);
    }

    // Lista se arhivira samo u trenutku kada poslednja namirnica bude kupljena.
    // Zato ponovo aktivirana lista ostaje aktivna iako je na njoj vec sve kupljeno.
    private boolean promeni(Consumer<List<StavkaKupovine>> izmena) {
        ListaKupovine trenutna = lista.getValue();
        if (trenutna == null) {
            return false;
        }
        List<StavkaKupovine> pre = kopije(trenutna.getStavke());
        boolean bilaZavrsena = trenutna.jeZavrsena();
        izmena.accept(trenutna.getStavke());

        boolean arhiviraj = !trenutna.isTrajna() && !bilaZavrsena && trenutna.jeZavrsena();
        if (arhiviraj) {
            preArhiviranja = pre;
        }
        upisi(trenutna, trenutna.getStavke(), arhiviraj || trenutna.isArhivirana());
        return arhiviraj;
    }

    private void upisi(ListaKupovine trenutna, List<StavkaKupovine> stavke, boolean arhivirana) {
        repository.sacuvajStavke(korisnikId, trenutna.getId(), stavke, arhivirana);
    }

    private static List<StavkaKupovine> kopije(List<StavkaKupovine> stavke) {
        List<StavkaKupovine> kopije = new ArrayList<>();
        for (StavkaKupovine stavka : stavke) {
            kopije.add(stavka.kopija());
        }
        return kopije;
    }
}