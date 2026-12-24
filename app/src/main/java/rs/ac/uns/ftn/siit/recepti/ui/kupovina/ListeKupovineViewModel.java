package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.repository.ListaKupovineRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;

public class ListeKupovineViewModel extends AndroidViewModel {

    private final ListaKupovineRepository repository = ListaKupovineRepository.getInstance();
    private final String korisnikId;
    private final LiveData<List<ListaKupovine>> aktivne;

    public ListeKupovineViewModel(@NonNull Application application) {
        super(application);
        korisnikId = SesijaKorisnika.getInstance(application).getKorisnikId();
        // Neprijavljenog korisnika MainActivity salje na prijavu, pa za njega nema sta da se ucita.
        aktivne = korisnikId == null ? new MutableLiveData<>() : repository.getAktivne(korisnikId);
    }

    public LiveData<List<ListaKupovine>> getAktivne() {
        return aktivne;
    }

    public void sacuvaj(ListaKupovine lista) {
        if (lista.getId() == null) {
            repository.kreiraj(korisnikId, lista);
        } else {
            repository.izmeni(korisnikId, lista);
        }
    }

    public void obrisi(ListaKupovine lista) {
        repository.obrisi(korisnikId, lista.getId());
    }
}