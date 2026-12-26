package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.domain.Barkod;

// Rucni unos bar-koda, kada kamera nije dozvoljena ili kod ne moze da se procita.
public class UnosBarkodaDialog extends DialogFragment {

    private static final String OZNAKA = "unos_barkoda";
    private static final String KLJUC_REZULTATA = "unos_barkoda_rezultat";
    private static final String BARKOD = "barkod";

    private EditText unosBarkod;
    private TextInputLayout poljeBarkod;

    public static void prikazi(FragmentManager manager) {
        if (manager.findFragmentByTag(OZNAKA) == null) {
            new UnosBarkodaDialog().show(manager, OZNAKA);
        }
    }

    public static void slusajUnos(FragmentManager manager, LifecycleOwner vlasnik,
                                  Consumer<String> unet) {
        manager.setFragmentResultListener(KLJUC_REZULTATA, vlasnik,
                (kljuc, rezultat) -> unet.accept(rezultat.getString(BARKOD)));
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_unos_barkoda, null);
        unosBarkod = forma.findViewById(R.id.unos_barkod);
        poljeBarkod = forma.findViewById(R.id.polje_barkod);

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.barkod_naslov)
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.barkod_pronadji, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Klik se postavlja ovde da se prozor ne bi zatvorio kada kod nije ispravan
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> potvrdi());
    }

    private void potvrdi() {
        String barkod = unosBarkod.getText().toString().trim();
        if (!Barkod.ispravan(barkod)) {
            poljeBarkod.setError(getString(R.string.barkod_greska));
            return;
        }
        Bundle rezultat = new Bundle();
        rezultat.putString(BARKOD, barkod);
        getParentFragmentManager().setFragmentResult(KLJUC_REZULTATA, rezultat);
        dismiss();
    }
}