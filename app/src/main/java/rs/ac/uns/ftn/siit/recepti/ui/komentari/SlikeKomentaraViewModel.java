package rs.ac.uns.ftn.siit.recepti.ui.komentari;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.repository.SlikaRepository;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Slike u formi za komentar. Slika se otprema cim se izabere, a u komentar se upisuje samo njen id.
// Ako se forma zatvori bez cuvanja, otpremljene slike se brisu, da ne zauzimaju prostor u bazi.
public class SlikeKomentaraViewModel extends ViewModel {

    // Isto ogranicenje stoji i u firestore.rules
    public static final int MAX_SLIKA = 10;

    public enum Greska { PREVISE_SLIKA, NIJE_OTPREMLJENA }

    private final SlikaRepository repository = SlikaRepository.getInstance();
    private final MutableLiveData<List<String>> slike = new MutableLiveData<>();
    private final MutableLiveData<Integer> otpremanje = new MutableLiveData<>(0);
    private final MutableLiveData<Greska> greska = new MutableLiveData<>();
    private final Set<String> otpremljene = new HashSet<>();
    private List<String> pocetne;
    private boolean cuvaSe;
    private boolean zatvorena;

    // pocetne su slike koje komentar vec ima, kada se menja
    public void postavi(List<String> pocetne) {
        if (this.pocetne == null) {
            this.pocetne = pocetne;
            slike.setValue(new ArrayList<>(pocetne));
        }
    }

    public LiveData<List<String>> getSlike() {
        return slike;
    }

    // Broj slika koje se trenutno otpremaju
    public LiveData<Integer> getOtpremanje() {
        return otpremanje;
    }

    public LiveData<Greska> getGreska() {
        return greska;
    }

    public void greskaPrikazana() {
        greska.setValue(null);
    }

    public boolean promenjene() {
        return !slike.getValue().equals(pocetne);
    }

    public void dodaj(Context context, Uri uri) {
        if (slike.getValue().size() + otpremanje.getValue() >= MAX_SLIKA) {
            greska.setValue(Greska.PREVISE_SLIKA);
            return;
        }
        otpremanje.setValue(otpremanje.getValue() + 1);
        repository.sacuvaj(context, uri, new Callback<String>() {
            @Override
            public void uspeh(String slikaId) {
                if (zatvorena) {
                    obrisi(slikaId);
                    return;
                }
                otpremljene.add(slikaId);
                List<String> nove = new ArrayList<>(slike.getValue());
                nove.add(slikaId);
                slike.setValue(nove);
                otpremanje.setValue(otpremanje.getValue() - 1);
            }

            @Override
            public void greska(Exception e) {
                otpremanje.setValue(otpremanje.getValue() - 1);
                greska.setValue(Greska.NIJE_OTPREMLJENA);
            }
        });
    }

    public void ukloni(String slikaId) {
        List<String> nove = new ArrayList<>(slike.getValue());
        nove.remove(slikaId);
        slike.setValue(nove);
        // Slika koju komentar vec ima brise se tek kada se izmena sacuva
        if (otpremljene.remove(slikaId)) {
            obrisi(slikaId);
        }
    }

    // Dok se komentar upisuje, slike se ne smeju brisati cak ni ako se ekran zatvori
    public void setCuvaSe(boolean cuvaSe) {
        this.cuvaSe = cuvaSe;
    }

    public void komentarSacuvan() {
        otpremljene.clear();
        for (String slikaId : pocetne) {
            if (!slike.getValue().contains(slikaId)) {
                obrisi(slikaId);
            }
        }
    }

    @Override
    protected void onCleared() {
        zatvorena = true;
        if (!cuvaSe) {
            for (String slikaId : otpremljene) {
                obrisi(slikaId);
            }
        }
    }

    private void obrisi(String slikaId) {
        repository.obrisi(slikaId, new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
            }

            @Override
            public void greska(Exception e) {
                Log.w("SlikeKomentara", "Slika " + slikaId + " nije obrisana", e);
            }
        });
    }
}