package rs.ac.uns.ftn.siit.recepti.data.sync;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

// Android ga poziva kada alarm istekne, i kada se telefon ponovo pokrene.
// Radi i kada je aplikacija zatvorena.
public class PodsetnikReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (AlarmiKupovine.AKCIJA_PODSETI.equals(intent.getAction()) && intent.getData() != null) {
            AlarmiKupovine.posalji(context, intent.getData().getLastPathSegment());
        } else {
            AlarmiKupovine.vratiSve(context);
        }
    }
}