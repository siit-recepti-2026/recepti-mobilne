package rs.ac.uns.ftn.siit.recepti.data.sync;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.Notifikacija;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;
import rs.ac.uns.ftn.siit.recepti.util.Callback;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;
import rs.ac.uns.ftn.siit.recepti.util.NotifikacijeHelper;

// Alarmi za planirane kupovine. Svaka lista sa terminom ima najvise jedan alarm.
// Zakazani alarmi se pamte i u SharedPreferences, jer ih Android brise kad se telefon ugasi.
public final class AlarmiKupovine {

    static final String AKCIJA_PODSETI = "rs.ac.uns.ftn.siit.recepti.PODSETI_NA_KUPOVINU";

    // Koliko minuta pre zadatog vremena stize podsetnik
    private static final int MINUTA_RANIJE = 0;

    private static final String OZNAKA = "AlarmiKupovine";
    private static final String PODESAVANJA = "podsetnici_kupovine";

    private AlarmiKupovine() {
    }

    // Posle poziva alarme imaju tacno one liste koje su prosledjene i imaju termin.
    static void uskladi(Context context, String korisnikId, List<ListaKupovine> liste) {
        SharedPreferences zakazani = zakazani(context);
        Set<String> visak = new HashSet<>(zakazani.getAll().keySet());

        for (ListaKupovine lista : liste) {
            if (lista.getPlaniraniDatum() == null) {
                continue;
            }
            long termin = lista.getPlaniraniDatum().getTime();
            String zapis = korisnikId + "|" + termin + "|" + lista.getNaziv();
            boolean vecZakazan = zapis.equals(zakazani.getString(lista.getId(), null));
            // Prosli termin se ne zakazuje, osim ako je podsetnik propusten dok je telefon bio ugasen
            if (vecZakazan || vremeAlarma(termin) > System.currentTimeMillis()) {
                zakazani.edit().putString(lista.getId(), zapis).apply();
                postaviAlarm(context, lista.getId(), termin);
                visak.remove(lista.getId());
            }
        }

        for (String listaId : visak) {
            zakazani.edit().remove(listaId).apply();
            alarmManager(context).cancel(namera(context, listaId));
        }
    }

    // Posle ponovnog pokretanja telefona ili promene dozvole.
    static void vratiSve(Context context) {
        SharedPreferences zakazani = zakazani(context);
        for (String listaId : zakazani.getAll().keySet()) {
            postaviAlarm(context, listaId, termin(zakazani.getString(listaId, "")));
        }
    }

    // Poziva se kada alarm istekne.
    static void posalji(Context context, String listaId) {
        SharedPreferences zakazani = zakazani(context);
        String zapis = zakazani.getString(listaId, null);
        if (zapis == null) {
            return;
        }
        zakazani.edit().remove(listaId).apply();

        String[] delovi = zapis.split("\\|", 3);
        NotifikacijeHelper.sacuvajIPrikazi(context, delovi[0], TipNotifikacije.PLANIRANA_KUPOVINA,
                context.getString(R.string.podsetnik_naslov),
                context.getString(R.string.podsetnik_tekst, delovi[2],
                        Datumi.prikaziSaVremenom(new Date(termin(zapis)))),
                NotifikacijeHelper.LINK_LISTA + listaId,
                new Callback<Notifikacija>() {
                    @Override
                    public void uspeh(Notifikacija notifikacija) {
                    }

                    @Override
                    public void greska(Exception e) {
                        Log.w(OZNAKA, "Podsetnik nije sacuvan", e);
                    }
                });
    }

    public static boolean tacnoVremeDozvoljeno(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || alarmManager(context).canScheduleExactAlarms();
    }

    private static void postaviAlarm(Context context, String listaId, long termin) {
        AlarmManager alarmi = alarmManager(context);
        PendingIntent namera = namera(context, listaId);
        if (tacnoVremeDozvoljeno(context)) {
            alarmi.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, vremeAlarma(termin), namera);
        } else {
            // Bez dozvole Android sam bira trenutak, pa podsetnik moze malo da kasni
            alarmi.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, vremeAlarma(termin), namera);
        }
    }

    // Android razlikuje alarme po adresi u setData, pa ista lista uvek menja svoj alarm.
    private static PendingIntent namera(Context context, String listaId) {
        Intent intent = new Intent(context, PodsetnikReceiver.class)
                .setAction(AKCIJA_PODSETI)
                .setData(Uri.parse("recepti://lista/" + listaId));
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static long vremeAlarma(long termin) {
        return termin - TimeUnit.MINUTES.toMillis(MINUTA_RANIJE);
    }

    // Zapis je oblika "korisnikId|termin|naziv".
    private static long termin(String zapis) {
        return Long.parseLong(zapis.split("\\|", 3)[1]);
    }

    private static AlarmManager alarmManager(Context context) {
        return context.getSystemService(AlarmManager.class);
    }

    private static SharedPreferences zakazani(Context context) {
        return context.getSharedPreferences(PODESAVANJA, Context.MODE_PRIVATE);
    }
}