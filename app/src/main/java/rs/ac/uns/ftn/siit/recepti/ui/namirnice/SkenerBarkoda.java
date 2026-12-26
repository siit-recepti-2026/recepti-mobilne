package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.Manifest;
import android.content.pm.PackageManager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import android.widget.Toast;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.function.Consumer;

import rs.ac.uns.ftn.siit.recepti.R;

// Skeniranje bar-koda kamerom, zajedno sa trazenjem dozvole.
// Pravi se u onCreate fragmenta, jer Android tada dozvoljava registraciju rezultata.
public class SkenerBarkoda {

    private final Fragment fragment;
    private final ActivityResultLauncher<ScanOptions> skener;
    private final ActivityResultLauncher<String> dozvola;

    // rucniUnos se poziva ako nema dozvole ili ako kod nije procitan.
    public SkenerBarkoda(Fragment fragment, Consumer<String> procitan, Runnable rucniUnos) {
        this.fragment = fragment;
        skener = fragment.registerForActivityResult(new ScanContract(), rezultat -> {
            if (rezultat.getContents() != null) {
                procitan.accept(rezultat.getContents());
            } else {
                rucniUnos.run();
            }
        });
        dozvola = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), data -> {
                    if (data) {
                        otvoriKameru();
                    } else {
                        // Posle dva odbijanja Android vise ne pita, pa korisnik mora da zna gde se ukljucuje
                        Toast.makeText(fragment.requireContext(),
                                R.string.skeniranje_bez_dozvole, Toast.LENGTH_LONG).show();
                        rucniUnos.run();
                    }
                });
    }

    public void pokreni() {
        if (ContextCompat.checkSelfPermission(fragment.requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            otvoriKameru();
        } else {
            dozvola.launch(Manifest.permission.CAMERA);
        }
    }

    private void otvoriKameru() {
        skener.launch(new ScanOptions()
                .setCaptureActivity(SkenerActivity.class)
                .setPrompt(fragment.getString(R.string.skeniranje_uputstvo))
                .setBeepEnabled(false)
                .setOrientationLocked(false));
    }
}