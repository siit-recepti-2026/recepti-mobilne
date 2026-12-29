package rs.ac.uns.ftn.siit.recepti.ui.komentari;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;
import rs.ac.uns.ftn.siit.recepti.data.model.StanjeSesije;
import rs.ac.uns.ftn.siit.recepti.data.repository.KomentarRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.KorisnikRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.domain.Diskusija;
import rs.ac.uns.ftn.siit.recepti.domain.StavkaDiskusije;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Pamti komentare, izabrani redosled i otvorene nizove odgovora.
public class DiskusijaViewModel extends AndroidViewModel {

    public enum Cuvanje { U_TOKU, USPELO, NEUSPELO }

    private final KomentarRepository repository = KomentarRepository.getInstance();
    private final SesijaKorisnika sesija;
    private final MediatorLiveData<List<StavkaDiskusije>> stavke = new MediatorLiveData<>();
    private final MediatorLiveData<Map<String, String>> slikeAutora = new MediatorLiveData<>();
    private final Set<String> praceniAutori = new HashSet<>();
    private final MutableLiveData<Cuvanje> cuvanje = new MutableLiveData<>();
    private final MutableLiveData<Boolean> brisanjeNeuspelo = new MutableLiveData<>(false);
    private final Set<String> otvoreni = new HashSet<>();
    private List<Komentar> komentari;
    private boolean najnovijiPrvo = true;
    private String receptId;

    public DiskusijaViewModel(@NonNull Application application) {
        super(application);
        sesija = SesijaKorisnika.getInstance(application);
    }

    public void postavi(String receptId) {
        if (this.receptId == null) {
            this.receptId = receptId;
            stavke.addSource(repository.getKomentari(receptId), novi -> {
                komentari = novi;
                slozi();
                pratiSlikeAutora();
            });
            slikeAutora.addSource(sesija.getStanje(), stanje -> pratiSlikeAutora());
        }
    }

    // Redovi za prikaz; null ako citanje komentara nije uspelo
    public LiveData<List<StavkaDiskusije>> getStavke() {
        return stavke;
    }

    // Id slike profila za svakog autora; null ako je autor nema
    public LiveData<Map<String, String>> getSlikeAutora() {
        return slikeAutora;
    }

    // Slika se cita iz profila, a ne iz komentara, pa se posle promene slike profila svuda vidi nova.
    // Profile moze da cita samo prijavljen korisnik, zato gost vidi prvo slovo imena.
    private void pratiSlikeAutora() {
        if (komentari == null || sesija.getKorisnikId() == null) {
            return;
        }
        for (Komentar komentar : komentari) {
            String autorId = komentar.getAutorId();
            if (praceniAutori.add(autorId)) {
                slikeAutora.addSource(KorisnikRepository.getInstance().getProfil(autorId), profil -> {
                    Map<String, String> slike = new HashMap<>();
                    if (slikeAutora.getValue() != null) {
                        slike.putAll(slikeAutora.getValue());
                    }
                    slike.put(autorId, profil == null ? null : profil.getSlikaId());
                    slikeAutora.setValue(slike);
                });
            }
        }
    }

    public LiveData<StanjeSesije> getSesija() {
        return sesija.getStanje();
    }

    // null za gosta
    @Nullable
    public String getKorisnikId() {
        return sesija.getKorisnikId();
    }

    public boolean isNajnovijiPrvo() {
        return najnovijiPrvo;
    }

    public void setNajnovijiPrvo(boolean najnovijiPrvo) {
        this.najnovijiPrvo = najnovijiPrvo;
        slozi();
    }

    public void promeniPrikazOdgovora(String komentarId) {
        if (!otvoreni.remove(komentarId)) {
            otvoreni.add(komentarId);
        }
        slozi();
    }

    private void slozi() {
        stavke.setValue(komentari == null ? null : Diskusija.slozi(komentari, najnovijiPrvo, otvoreni));
    }

    public LiveData<Cuvanje> getCuvanje() {
        return cuvanje;
    }

    // Poziva se kada se forma otvori, da ne bi videla ishod prethodnog cuvanja
    public void ocistiCuvanje() {
        cuvanje.setValue(null);
    }

    public void dodaj(String tekst, List<String> slikeIds, @Nullable String roditeljId) {
        if (!pocniCuvanje()) {
            return;
        }
        repository.dodaj(receptId, sesija.getKorisnikId(), tekst, slikeIds, roditeljId, kraj(() -> {
            // Niz u koji je odgovor stigao se otvara, da korisnik odmah vidi svoj odgovor
            String glavni = roditeljId == null || komentari == null
                    ? null : Diskusija.glavniId(komentari, roditeljId);
            if (glavni != null) {
                otvoreni.add(glavni);
                slozi();
            }
        }));
    }

    public void izmeni(String komentarId, String tekst, List<String> slikeIds) {
        if (pocniCuvanje()) {
            repository.izmeni(receptId, komentarId, tekst, slikeIds, kraj(() -> { }));
        }
    }

    private boolean pocniCuvanje() {
        if (cuvanje.getValue() == Cuvanje.U_TOKU) {
            return false;
        }
        // Recept jos nije ucitan ako je Android ugasio aplikaciju dok je forma bila otvorena
        if (receptId == null || sesija.getKorisnikId() == null) {
            cuvanje.setValue(Cuvanje.NEUSPELO);
            return false;
        }
        cuvanje.setValue(Cuvanje.U_TOKU);
        return true;
    }

    private Callback<Void> kraj(Runnable posleUspeha) {
        return new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
                posleUspeha.run();
                cuvanje.setValue(Cuvanje.USPELO);
            }

            @Override
            public void greska(Exception e) {
                cuvanje.setValue(Cuvanje.NEUSPELO);
            }
        };
    }

    public void obrisi(String komentarId) {
        repository.obrisi(receptId, komentarId, new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
                // Obrisan komentar sam nestaje iz prikaza, jer se komentari prate uzivo
            }

            @Override
            public void greska(Exception e) {
                brisanjeNeuspelo.setValue(true);
            }
        });
    }

    public LiveData<Boolean> getBrisanjeNeuspelo() {
        return brisanjeNeuspelo;
    }

    public void porukaBrisanjaPrikazana() {
        brisanjeNeuspelo.setValue(false);
    }
}