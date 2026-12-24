package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.IzborJedinice;

// Forma za kolicinu i jedinicu namirnice na listi. Otvara se iz ListaKupovineFragment.
public class StavkaKupovineDialog extends DialogFragment {

    private static final String STAVKA = "stavka";

    private StavkaKupovine stavka;
    private EditText unosKolicina;
    private Spinner izborJedinica;
    private TextInputLayout poljeKolicina;

    public static StavkaKupovineDialog napravi(StavkaKupovine stavka) {
        Bundle argumenti = new Bundle();
        argumenti.putSerializable(STAVKA, stavka);
        StavkaKupovineDialog dialog = new StavkaKupovineDialog();
        dialog.setArguments(argumenti);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        stavka = (StavkaKupovine) requireArguments().getSerializable(STAVKA);
        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_stavka_kupovine, null);
        poljeKolicina = forma.findViewById(R.id.polje_kolicina_stavke);
        unosKolicina = forma.findViewById(R.id.unos_kolicina_stavke);
        izborJedinica = forma.findViewById(R.id.izbor_jedinica_stavke);

        unosKolicina.setText(Kolicina.prikazi(stavka.getKolicina()));
        IzborJedinice.pripremi(izborJedinica, stavka.getMernaJedinica());

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(stavka.getNaziv())
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.sacuvaj, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Klik se postavlja ovde da se forma ne bi zatvorila kada unos nije ispravan
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> sacuvaj());
    }

    private void sacuvaj() {
        try {
            stavka.setKolicina(Kolicina.procitaj(unosKolicina.getText().toString()));
        } catch (NumberFormatException e) {
            poljeKolicina.setError(getString(R.string.evidencija_kolicina_greska));
            return;
        }
        stavka.setMernaJedinica(IzborJedinice.procitaj(izborJedinica));

        new ViewModelProvider(requireParentFragment()).get(ListaKupovineViewModel.class).sacuvaj(stavka);
        dismiss();
    }
}