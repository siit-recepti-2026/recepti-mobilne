package rs.ac.uns.ftn.siit.recepti.data.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.firebase.auth.FirebaseAuth;

import java.util.concurrent.ExecutionException;

import rs.ac.uns.ftn.siit.recepti.data.repository.EvidencijaRepository;

// Posao u pozadini koji uskladjuje evidenciju sa Firestore-om kada ima interneta.
public class EvidencijaWorker extends Worker {

    private static final String OZNAKA = "EvidencijaWorker";
    private static final String KORISNIK_ID = "korisnikId";

    public EvidencijaWorker(@NonNull Context context, @NonNull WorkerParameters parametri) {
        super(context, parametri);
    }

    public static void zakazi(Context context, String korisnikId) {
        OneTimeWorkRequest posao = new OneTimeWorkRequest.Builder(EvidencijaWorker.class)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .setInputData(new Data.Builder().putString(KORISNIK_ID, korisnikId).build())
                .build();
        // Po korisniku ceka najvise jedan posao, jer svaki salje sve sto nije poslato
        WorkManager.getInstance(context).enqueueUniqueWork(
                "evidencija_" + korisnikId, ExistingWorkPolicy.REPLACE, posao);
    }

    @NonNull
    @Override
    public Result doWork() {
        String korisnikId = getInputData().getString(KORISNIK_ID);
        // Posle odjave nema prava na slanje. Izmene ostaju u telefonu do sledece prijave.
        if (korisnikId == null || !korisnikId.equals(FirebaseAuth.getInstance().getUid())) {
            return Result.success();
        }
        try {
            EvidencijaRepository.getInstance(getApplicationContext()).sinhronizuj(korisnikId);
            return Result.success();
        } catch (ExecutionException e) {
            Log.w(OZNAKA, "Evidencija nije uskladjena, pokusava se ponovo", e);
            return Result.retry();
        } catch (InterruptedException e) {
            // WorkManager je prekinuo posao
            Thread.currentThread().interrupt();
            return Result.retry();
        }
    }
}