package rs.ac.uns.ftn.siit.recepti.util;

import android.content.Context;
import androidx.core.app.NotificationManagerCompat;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import java.util.List;
import java.util.Objects;
import rs.ac.uns.ftn.siit.recepti.data.model.Notifikacija;
import rs.ac.uns.ftn.siit.recepti.data.repository.NotifikacijaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;

// Prati obaveštenja aktivnog naloga dok proces aplikacije radi, uključujući pozadinu.
public final class NotifikacijeUzivo {
    private static NotifikacijeUzivo instanca;
    private final Context context;
    private String uid;
    private LiveData<List<Notifikacija>> lista;
    private final Observer<List<Notifikacija>> posmatrac = this::prikazi;

    private NotifikacijeUzivo(Context context) {
        this.context = context.getApplicationContext();
        NotifikacijeHelper.napraviKanale(this.context);
        SesijaKorisnika.getInstance(this.context).getStanje().observeForever(stanje ->
                promeniPrimaoca(stanje.getKorisnikId()));
    }

    public static synchronized NotifikacijeUzivo getInstance(Context context) {
        if (instanca == null) instanca = new NotifikacijeUzivo(context);
        return instanca;
    }

    private void promeniPrimaoca(String noviUid) {
        if (Objects.equals(uid, noviUid)) return;
        if (lista != null) lista.removeObserver(posmatrac);
        if (uid != null) NotificationManagerCompat.from(context).cancelAll();
        uid = noviUid;
        lista = uid == null ? null : NotifikacijaRepository.getInstance().getNotifikacije(uid);
        if (lista != null) lista.observeForever(posmatrac);
    }

    public void osvezi() {
        if (lista != null) prikazi(lista.getValue());
    }

    private void prikazi(List<Notifikacija> notifikacije) {
        if (uid == null || notifikacije == null) return;
        for (Notifikacija n : notifikacije) NotifikacijeHelper.prikazi(context, uid, n);
    }
}
