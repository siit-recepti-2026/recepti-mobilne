package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.sync.AlarmiKupovine;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;

// Dozvola "Alarmi i podsetnici", bez koje podsetnik moze da kasni.
final class DozvolaAlarma {

    private static final String PODESAVANJA = "dozvola_alarma";
    private static final String TRAZENA = "trazena";

    private DozvolaAlarma() {
    }

    // Pita samo jednom. Dozvola se ukljucuje u podesavanjima telefona.
    static void zatrazi(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || AlarmiKupovine.tacnoVremeDozvoljeno(context)) {
            return;
        }
        SharedPreferences podaci = context.getSharedPreferences(PODESAVANJA, Context.MODE_PRIVATE);
        if (podaci.getBoolean(TRAZENA, false)) {
            return;
        }
        podaci.edit().putBoolean(TRAZENA, true).apply();
        DijalogPotvrde.prikazi(context,
                context.getString(R.string.podsetnik_dozvola_naslov),
                context.getString(R.string.podsetnik_dozvola_poruka),
                R.string.podsetnik_dozvola_otvori,
                () -> context.startActivity(new Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + context.getPackageName()))));
    }
}