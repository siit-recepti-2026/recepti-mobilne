package rs.ac.uns.ftn.siit.recepti.data.sync;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Notifikacija;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;
import rs.ac.uns.ftn.siit.recepti.data.repository.EvidencijaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.RokTrajanja;
import rs.ac.uns.ftn.siit.recepti.util.Callback;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;
import rs.ac.uns.ftn.siit.recepti.util.NotifikacijeHelper;

// Posao u pozadini koji jednom dnevno proverava rokove i salje obavestenja.
public class RokTrajanjaWorker extends Worker {

    // Za odbranu skratiti, na primer TimeUnit.SECONDS.toMillis(30)
    private static final long RAZMAK_PROVERA = TimeUnit.DAYS.toMillis(1);

    private static final String OZNAKA = "RokTrajanjaWorker";
    private static final String KORISNIK_ID = "korisnikId";
    private static final String PODESAVANJA = "obavesteni_rokovi";

    public RokTrajanjaWorker(@NonNull Context context, @NonNull WorkerParameters parametri) {
        super(context, parametri);
    }

    // Proverava rokove odmah, a zatim se posao sam ponavlja na RAZMAK_PROVERA.
    public static void zakazi(Context context, String korisnikId) {
        zakazi(context, korisnikId, 0, ExistingWorkPolicy.REPLACE);
    }

    // PeriodicWorkRequest se ne koristi jer ne dozvoljava razmak kraci od 15 minuta.
    private static void zakazi(Context context, String korisnikId, long odlaganje,
                               ExistingWorkPolicy pravilo) {
        OneTimeWorkRequest posao = new OneTimeWorkRequest.Builder(RokTrajanjaWorker.class)
                .setInitialDelay(odlaganje, TimeUnit.MILLISECONDS)
                .setInputData(new Data.Builder().putString(KORISNIK_ID, korisnikId).build())
                .build();
        WorkManager.getInstance(context)
                .enqueueUniqueWork("rok_trajanja_" + korisnikId, pravilo, posao);
    }

    @NonNull
    @Override
    public Result doWork() {
        String korisnikId = getInputData().getString(KORISNIK_ID);
        // Posle odjave provere prestaju, a sledeca prijava ih ponovo pokrece.
        if (korisnikId == null || !korisnikId.equals(FirebaseAuth.getInstance().getUid())) {
            return Result.success();
        }
        proveriRokove(getApplicationContext(), korisnikId);
        if (!isStopped()) {
            zakazi(getApplicationContext(), korisnikId, RAZMAK_PROVERA,
                    ExistingWorkPolicy.APPEND_OR_REPLACE);
        }
        return Result.success();
    }

    // synchronized: dve provere u isto vreme bi za istu namirnicu poslale dva obavestenja.
    private static synchronized void proveriRokove(Context context, String korisnikId) {
        SharedPreferences podaci =
                context.getSharedPreferences(PODESAVANJA, Context.MODE_PRIVATE);
        Set<String> obavesteni = podaci.getStringSet(korisnikId, new HashSet<>());
        Set<String> novi = new HashSet<>();

        for (StavkaEvidencije stavka : EvidencijaRepository.getInstance(context).ucitaj(korisnikId)) {
            if (!RokTrajanja.uskoroIstice(stavka.getRokTrajanja(), LocalDate.now(),
                    RokTrajanja.DANA_PRE_ISTEKA)) {
                continue;
            }
            // Isti rok iste stavke se javlja jednom, a promenjen rok ponovo.
            String kljuc = stavka.getId() + "|" + stavka.getRokTrajanja();
            if (!obavesteni.contains(kljuc)) {
                obavesti(context, korisnikId, stavka);
            }
            novi.add(kljuc);
        }
        podaci.edit().putStringSet(korisnikId, novi).apply();
    }

    private static void obavesti(Context context, String korisnikId, StavkaEvidencije stavka) {
        NotifikacijeHelper.sacuvajIPrikazi(context, korisnikId, TipNotifikacije.ISTEK_ROKA,
                context.getString(R.string.rok_obavestenje_naslov, stavka.getNaziv()),
                context.getString(R.string.rok_obavestenje_tekst,
                        Datumi.prikazi(stavka.getRokTrajanja())),
                NotifikacijeHelper.LINK_EVIDENCIJA,
                new Callback<Notifikacija>() {
                    @Override
                    public void uspeh(Notifikacija notifikacija) {
                    }

                    @Override
                    public void greska(Exception e) {
                        Log.w(OZNAKA, "Obavestenje nije sacuvano", e);
                    }
                });
    }
}