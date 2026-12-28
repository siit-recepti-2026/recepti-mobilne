package rs.ac.uns.ftn.siit.recepti.ui.profil;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class ProfilViewModel extends ViewModel {

    private final KorisnikRepository korisnici = KorisnikRepository.getInstance();
    private final MutableLiveData<Boolean> cuvanjeSlike = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> izmenaNeuspela = new MutableLiveData<>(false);
    // null dok nema dodele; true ili false kad se zavrsi
    private final MutableLiveData<Boolean> dodelaUspela = new MutableLiveData<>();
    private final MutableLiveData<Boolean> dodelaUToku = new MutableLiveData<>(false);

    private String uid;
    private LiveData<Korisnik> profil;
    private final MediatorLiveData<List<KarticaRecepta>> recepti = new MediatorLiveData<>();

    public void postavi(String uid) {
        if (this.uid == null) {
            this.uid = uid;
            profil = korisnici.getProfil(uid);
        }
    }

    public LiveData<Korisnik> getProfil() { return profil; }
    public LiveData<List<KarticaRecepta>> getRecepti() { return recepti; }

    // Ponovo se cita pri svakom povratku na profil, jer je recept u medjuvremenu mogao biti obrisan
    public void ucitajRecepte() {
        LiveData<List<Recept>> izvor = ReceptRepository.getInstance().getReceptiAutora(uid);
        recepti.addSource(izvor, lista -> {
            recepti.removeSource(izvor);
            List<KarticaRecepta> kartice = new ArrayList<>();
            for (Recept r : lista) {
                kartice.add(KarticaRecepta.od(r));
            }
            recepti.setValue(kartice);
        });
    }
    public LiveData<Boolean> getCuvanjeSlike() { return cuvanjeSlike; }
    public LiveData<Boolean> getIzmenaNeuspela() { return izmenaNeuspela; }

    public void izmeniBiografiju(String biografija) {
        korisnici.izmeniBiografiju(biografija, kraj());
    }

    public void izmeniRegion(@Nullable Lokacija region) {
        korisnici.izmeniRegion(region, kraj());
    }

    public void promeniSliku(Context context, Uri uri) {
        if (Boolean.TRUE.equals(cuvanjeSlike.getValue())) {
            return;
        }
        Korisnik trenutni = profil.getValue();
        cuvanjeSlike.setValue(true);
        korisnici.promeniSliku(context, uri, trenutni == null ? null : trenutni.getSlikaId(),
                new Callback<String>() {
                    @Override
                    public void uspeh(String slikaId) {
                        cuvanjeSlike.setValue(false);
                    }

                    @Override
                    public void greska(Exception e) {
                        cuvanjeSlike.setValue(false);
                        izmenaNeuspela.setValue(true);
                    }
                });
    }

    public void porukaPrikazana() {
        izmenaNeuspela.setValue(false);
    }

    public LiveData<Boolean> getDodelaUspela() { return dodelaUspela; }
    public LiveData<Boolean> getDodelaUToku() { return dodelaUToku; }

    // Profil se prati uzivo, pa posle dodele sam pokaze oznaku i sakrije dugme
    public void dodeliUloguAdministratora() {
        if (Boolean.TRUE.equals(dodelaUToku.getValue())) {
            return;
        }
        dodelaUToku.setValue(true);
        korisnici.dodeliUloguAdministratora(uid, new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
                dodelaUToku.setValue(false);
                dodelaUspela.setValue(true);
            }

            @Override
            public void greska(Exception e) {
                dodelaUToku.setValue(false);
                dodelaUspela.setValue(false);
            }
        });
    }

    public void porukaDodelePrikazana() {
        dodelaUspela.setValue(null);
    }

    // Uspeh se ne javlja posebno: profil se prati uzivo, pa se izmena odmah vidi.
    private Callback<Void> kraj() {
        return new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
            }

            @Override
            public void greska(Exception e) {
                izmenaNeuspela.setValue(true);
            }
        };
    }
}
