package rs.ac.uns.ftn.siit.recepti.ui.recept;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;
import rs.ac.uns.ftn.siit.recepti.domain.ProsekOcena;
import rs.ac.uns.ftn.siit.recepti.domain.SkaliranjeRecepta;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public class DetaljiReceptaViewModel extends ViewModel {

    public enum Brisanje { U_TOKU, USPELO, NEUSPELO }

    private final MutableLiveData<Brisanje> brisanje = new MutableLiveData<>();
    private String receptId;
    private final MediatorLiveData<Recept> recept = new MediatorLiveData<>();

    private boolean tekUcitan;
    private final MutableLiveData<Integer> brojOsoba = new MutableLiveData<>();
    private int originalnoOsoba;

    public void postavi(String receptId) {
        if (this.receptId == null) {
            this.receptId = receptId;
            tekUcitan = true;
            osvezi();
        }
    }

    // Pri svakom povratku na ekran (npr. sa izmene recepta) recept se cita ponovo; prvi put ne, jer je tek ucitan
    public boolean trebaOsveziti() {
        if (tekUcitan) {
            tekUcitan = false;
            return false;
        }
        return receptId != null;
    }

    // Ponovo cita recept, npr. kad se autor vrati sa izmene
    public void osvezi() {
        LiveData<Recept> izvor = ReceptRepository.getInstance().getRecept(receptId);
        recept.addSource(izvor, r -> {
            recept.removeSource(izvor);
            recept.setValue(r);
        });
    }

    public LiveData<Recept> getRecept() { return recept; }


    // Posle ocenjivanja (sekcija 8) menja se samo prosek, pa recept ne mora ponovo da se cita
    public void postaviProsek(ProsekOcena prosek) {
        Recept trenutni = recept.getValue();
        if (trenutni != null) {
            trenutni.setProsecnaOcena(prosek.getProsek());
            trenutni.setBrojOcena(prosek.getBroj());
            recept.setValue(trenutni);
        }
    }

    // Izabran broj osoba (sekcija 4); cita ga i rezim kuvanja i dodavanje na listu za kupovinu
    public LiveData<Integer> getBrojOsoba() { return brojOsoba; }

    // Pri prvom ucitavanju, i ako je autor izmenio broj porcija, krece se od broja iz recepta
    public void postaviOriginalnoOsoba(int osoba) {
        if (brojOsoba.getValue() == null || osoba != originalnoOsoba) {
            originalnoOsoba = osoba;
            brojOsoba.setValue(Math.max(osoba, SkaliranjeRecepta.MIN_OSOBA));
        }
    }

    public void promeniBrojOsoba(int za) {
        Integer trenutno = brojOsoba.getValue();
        if (trenutno == null) {
            return;
        }
        int novo = Math.max(SkaliranjeRecepta.MIN_OSOBA, Math.min(SkaliranjeRecepta.MAX_OSOBA, trenutno + za));
        if (novo != trenutno) {
            brojOsoba.setValue(novo);
        }
    }
    public LiveData<Brisanje> getBrisanje() { return brisanje; }

    public LiveData<List<Namirnica>> getNamirnice() {
        return NamirnicaRepository.getInstance().getSveNamirnice();
    }

    public void obrisi() {
        if (brisanje.getValue() == Brisanje.U_TOKU) {
            return;
        }
        brisanje.setValue(Brisanje.U_TOKU);
        ReceptRepository.getInstance().obrisi(receptId, new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
                brisanje.setValue(Brisanje.USPELO);
            }

            @Override
            public void greska(Exception e) {
                brisanje.setValue(Brisanje.NEUSPELO);
            }
        });
    }

    public void porukaPrikazana() {
        brisanje.setValue(null);
    }
}
