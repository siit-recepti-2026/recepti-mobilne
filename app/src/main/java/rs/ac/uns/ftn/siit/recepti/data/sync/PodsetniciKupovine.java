package rs.ac.uns.ftn.siit.recepti.data.sync;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.repository.ListaKupovineRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;

// Dok aplikacija radi, prati aktivne liste prijavljenog korisnika i prema njima uskladjuje alarme.
// Zato nova, izmenjena, obrisana ili arhivirana lista ne mora sama da brine o svom podsetniku.
public final class PodsetniciKupovine {

    private static PodsetniciKupovine instanca;

    private final Context context;
    private final Observer<List<ListaKupovine>> posmatrac = this::uskladi;
    private String korisnikId;
    private LiveData<List<ListaKupovine>> liste;

    private PodsetniciKupovine(Context context) {
        this.context = context.getApplicationContext();
        SesijaKorisnika.getInstance(this.context).getStanje()
                .observeForever(stanje -> promeniKorisnika(stanje.getKorisnikId()));
    }

    public static synchronized void pokreni(Context context) {
        if (instanca == null) {
            instanca = new PodsetniciKupovine(context);
        }
    }

    private void promeniKorisnika(String noviId) {
        if (Objects.equals(korisnikId, noviId)) {
            return;
        }
        if (liste != null) {
            liste.removeObserver(posmatrac);
            liste = null;
        }
        korisnikId = noviId;
        if (noviId == null) {
            // Posle odjave nema ko da dobije podsetnik
            uskladi(Collections.emptyList());
            return;
        }
        liste = ListaKupovineRepository.getInstance().getAktivne(noviId);
        liste.observeForever(posmatrac);
    }

    private void uskladi(List<ListaKupovine> aktivne) {
        // null znaci da citanje nije uspelo, pa alarmi ostaju kakvi jesu
        if (aktivne != null) {
            AlarmiKupovine.uskladi(context, korisnikId, aktivne);
        }
    }
}