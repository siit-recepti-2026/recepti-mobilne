package rs.ac.uns.ftn.siit.recepti.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashSet;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.MainActivity;
import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Notifikacija;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;
import rs.ac.uns.ftn.siit.recepti.data.repository.NotifikacijaRepository;

public final class NotifikacijeHelper {
    public static final String AKCIJA_OTVORI = "rs.ac.uns.ftn.siit.recepti.OTVORI_NOTIFIKACIJE";
    public static final String PRIMALAC = "primalacId";
    public static final String LINK = "link";

    // Vrednost polja link: klik na obavestenje otvara evidenciju namirnica
    public static final String LINK_EVIDENCIJA = "evidencija";

    // Posle kose crte ide id liste za kupovinu koju klik otvara
    public static final String LINK_LISTA = "lista/";
    private static final String SISTEMSKE = "sistemske";
    private static final String PODSETNICI = "podsetnici";
    private static final String TAJMER = "tajmer";

    private NotifikacijeHelper() { }

    public static void napraviKanale(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(SISTEMSKE,
                context.getString(R.string.notif_kanal_sistemske), NotificationManager.IMPORTANCE_DEFAULT));
        manager.createNotificationChannel(new NotificationChannel(PODSETNICI,
                context.getString(R.string.notif_kanal_podsetnici), NotificationManager.IMPORTANCE_DEFAULT));
        NotificationChannel tajmer = new NotificationChannel(TAJMER,
                context.getString(R.string.notif_kanal_tajmer), NotificationManager.IMPORTANCE_HIGH);
        tajmer.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        manager.createNotificationChannel(tajmer);
    }

    // Koriste ga i WorkManager poslovi. Lokalni događaj se čuva i prikazuje samo svom korisniku.
    public static void sacuvajIPrikazi(Context context, String uid, TipNotifikacije tip,
                                     String naslov, String tekst, String link, Callback<Notifikacija> callback) {
        FirebaseUser korisnik = FirebaseAuth.getInstance().getCurrentUser();
        if (korisnik == null || !uid.equals(korisnik.getUid()) || !korisnik.isEmailVerified()) {
            callback.greska(new IllegalStateException("Sesija primaoca nije aktivna."));
            return;
        }
        if (tip != TipNotifikacije.ISTEK_ROKA && tip != TipNotifikacije.PLANIRANA_KUPOVINA
                && tip != TipNotifikacije.ISTEK_TAJMERA) {
            callback.greska(new IllegalArgumentException("Tip nije lokalni podsetnik."));
            return;
        }
        Notifikacija n = NotifikacijaRepository.getInstance().sacuvaj(uid, tip, naslov, tekst, link, callback);
        prikazi(context, uid, n);
    }

    public static synchronized void prikazi(Context context, String uid, Notifikacija n) {
        if (n == null || n.getId() == null || n.getTip() == null || n.isProcitana()) return;
        FirebaseUser korisnik = FirebaseAuth.getInstance().getCurrentUser();
        if (korisnik == null || !uid.equals(korisnik.getUid()) || !korisnik.isEmailVerified()) return;
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (!manager.areNotificationsEnabled()) return;
        SharedPreferences podaci = context.getSharedPreferences("prikazane_notifikacije", Context.MODE_PRIVATE);
        Set<String> prikazane = new HashSet<>(podaci.getStringSet(uid, new HashSet<>()));
        if (prikazane.contains(n.getId())) return;

        napraviKanale(context);
        String kanal = n.getTip() == TipNotifikacije.ISTEK_TAJMERA ? TAJMER :
                (n.getTip() == TipNotifikacije.ISTEK_ROKA || n.getTip() == TipNotifikacije.PLANIRANA_KUPOVINA)
                        ? PODSETNICI : SISTEMSKE;
        int id = n.getId().hashCode();
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(AKCIJA_OTVORI).putExtra(PRIMALAC, uid).putExtra(LINK, n.getLink())
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent klik = PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, kanal)
                .setSmallIcon(R.drawable.ic_sistemska_notifikacija)
                .setContentTitle(n.getNaslov()).setContentText(n.getTekst())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(n.getTekst()))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(klik).setAutoCancel(true);
        if (n.getDatum() != null) builder.setWhen(n.getDatum().getTime());
        manager.notify(uid, id, builder.build());
        prikazane.add(n.getId());
        podaci.edit().putStringSet(uid, prikazane).apply();
    }
}
