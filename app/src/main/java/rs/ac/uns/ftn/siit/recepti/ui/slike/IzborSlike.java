package rs.ac.uns.ftn.siit.recepti.ui.slike;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.Arrays;

import rs.ac.uns.ftn.siit.recepti.R;

// Izbor slike iz galerije ili kamerom. Pravi se kao polje fragmenta (pre onStart),
// jer se tada registruju pozivi drugih aplikacija:
//   private final IzborSlike izborSlike = new IzborSlike(this, uri -> ...);
// Dobijeni Uri se predaje SlikaRepository.sacuvaj(...).
public class IzborSlike {

    public interface Slusalac {
        void izabrana(Uri uri);
    }

    private final Fragment fragment;
    private final Slusalac slusalac;
    private final ActivityResultLauncher<PickVisualMediaRequest> galerija;
    private final ActivityResultLauncher<Uri> kamera;
    private final ActivityResultLauncher<String> dozvolaZaKameru;

    public IzborSlike(Fragment fragment, Slusalac slusalac) {
        this(fragment, 1, slusalac);
    }

    // najvise je broj slika koje mogu odjednom da se izaberu iz galerije.
    // Slusalac se poziva za svaku izabranu sliku posebno.
    public IzborSlike(Fragment fragment, int najvise, Slusalac slusalac) {
        this.fragment = fragment;
        this.slusalac = slusalac;
        if (najvise > 1) {
            galerija = fragment.registerForActivityResult(
                    new ActivityResultContracts.PickMultipleVisualMedia(najvise), izabrane -> {
                        for (Uri uri : izabrane) {
                            slusalac.izabrana(uri);
                        }
                    });
        } else {
            galerija = fragment.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    slusalac.izabrana(uri);
                }
            });
        }
        kamera = fragment.registerForActivityResult(new ActivityResultContracts.TakePicture(), uspelo -> {
            if (Boolean.TRUE.equals(uspelo)) {
                slusalac.izabrana(uriZaKameru());
            }
        });
        dozvolaZaKameru = fragment.registerForActivityResult(new ActivityResultContracts.RequestPermission(), odobreno -> {
            if (odobreno) {
                kamera.launch(uriZaKameru());
            } else {
                Toast.makeText(fragment.requireContext(), R.string.izbor_slike_bez_dozvole, Toast.LENGTH_LONG).show();
            }
        });
    }

    public void prikazi() {
        String[] opcije = {
                fragment.getString(R.string.izbor_slike_galerija),
                fragment.getString(R.string.izbor_slike_kamera)
        };
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(R.string.izbor_slike_naslov)
                .setItems(opcije, (dijalog, izbor) -> {
                    if (izbor == 0) {
                        izGalerije();
                    } else {
                        kamerom();
                    }
                })
                .show();
    }

    public void izGalerije() {
        galerija.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    // Kad aplikacija u manifestu ima dozvolu CAMERA (skener bar-koda), Android je trazi i za TakePicture.
    public void kamerom() {
        Context context = fragment.requireContext();
        if (dozvolaUManifestu(context, Manifest.permission.CAMERA)
                && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            dozvolaZaKameru.launch(Manifest.permission.CAMERA);
        } else {
            kamera.launch(uriZaKameru());
        }
    }

    // Uvek isti fajl, pa Uri vazi i ako se fragment ponovo napravi dok je kamera otvorena.
    private Uri uriZaKameru() {
        Context context = fragment.requireContext();
        File folder = new File(context.getCacheDir(), "slike");
        folder.mkdirs();
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", new File(folder, "kamera.jpg"));
    }

    private static boolean dozvolaUManifestu(Context context, String dozvola) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), PackageManager.GET_PERMISSIONS);
            return info.requestedPermissions != null
                    && Arrays.asList(info.requestedPermissions).contains(dozvola);
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}