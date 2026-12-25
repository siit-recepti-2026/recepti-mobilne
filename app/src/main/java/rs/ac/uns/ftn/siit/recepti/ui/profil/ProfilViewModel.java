package rs.ac.uns.ftn.siit.recepti.ui.profil;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class ProfilViewModel extends ViewModel {

    private final KorisnikRepository korisnici = KorisnikRepository.getInstance();
    private final MutableLiveData<Boolean> cuvanjeSlike = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> izmenaNeuspela = new MutableLiveData<>(false);

    private String uid;
    private LiveData<Korisnik> profil;

    public void postavi(String uid) {
        if (this.uid == null) {
            this.uid = uid;
            profil = korisnici.getProfil(uid);
        }
    }

    public LiveData<Korisnik> getProfil() { return profil; }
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
