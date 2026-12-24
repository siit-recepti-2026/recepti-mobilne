package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

// Forma za novu i za postojecu stavku evidencije. Otvara se iz NamirniceFragment.
public class StavkaEvidencijeDialog extends DialogFragment {

    private static final String STAVKA = "stavka";
    private static final String ROK = "rok";

    private StavkaEvidencije stavka;
    private EditText unosBrend;
    private EditText unosKolicina;
    private EditText unosRok;
    private Spinner izborJedinica;
    private TextInputLayout poljeKolicina;
    private String rok;

    public static StavkaEvidencijeDialog napravi(StavkaEvidencije stavka) {
        Bundle argumenti = new Bundle();
        argumenti.putSerializable(STAVKA, stavka);
        StavkaEvidencijeDialog dialog = new StavkaEvidencijeDialog();
        dialog.setArguments(argumenti);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        stavka = (StavkaEvidencije) requireArguments().getSerializable(STAVKA);
        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_stavka_evidencije, null);
        unosBrend = forma.findViewById(R.id.unos_brend);
        unosKolicina = forma.findViewById(R.id.unos_kolicina);
        unosRok = forma.findViewById(R.id.unos_rok);
        izborJedinica = forma.findViewById(R.id.izbor_jedinica);
        poljeKolicina = forma.findViewById(R.id.polje_kolicina);
        TextInputLayout poljeRok = forma.findViewById(R.id.polje_rok);

        pripremiJedinice();
        unosBrend.setText(stavka.getBrend());
        unosKolicina.setText(Kolicina.prikazi(stavka.getKolicina()));
        // Posle okretanja telefona vazi izabrani rok, a ne onaj iz baze
        postaviRok(savedInstanceState == null
                ? stavka.getRokTrajanja()
                : savedInstanceState.getString(ROK));

        unosRok.setOnClickListener(v -> otvoriKalendar());
        poljeRok.setEndIconOnClickListener(v -> postaviRok(null));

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

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(ROK, rok);
    }

    private void pripremiJedinice() {
        MernaJedinica[] jedinice = MernaJedinica.values();
        String[] oznake = new String[jedinice.length];
        for (int i = 0; i < jedinice.length; i++) {
            oznake[i] = getString(jedinice[i].getOznakaResId());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, oznake);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        izborJedinica.setAdapter(adapter);
        if (stavka.getMernaJedinica() != null) {
            izborJedinica.setSelection(stavka.getMernaJedinica().ordinal());
        }
    }

    private void postaviRok(String noviRok) {
        rok = noviRok;
        unosRok.setText(Datumi.prikazi(rok));
    }

    private void otvoriKalendar() {
        LocalDate pocetni = rok == null ? LocalDate.now() : LocalDate.parse(rok);
        // Kalendar mesece broji od nule, a LocalDate od jedan
        new DatePickerDialog(requireContext(),
                (kalendar, godina, mesec, dan) ->
                        postaviRok(LocalDate.of(godina, mesec + 1, dan).toString()),
                pocetni.getYear(), pocetni.getMonthValue() - 1, pocetni.getDayOfMonth())
                .show();
    }

    private void sacuvaj() {
        Double kolicina;
        try {
            kolicina = Kolicina.procitaj(unosKolicina.getText().toString());
        } catch (NumberFormatException e) {
            poljeKolicina.setError(getString(R.string.evidencija_kolicina_greska));
            return;
        }
        String brend = unosBrend.getText().toString().trim();

        stavka.setBrend(brend.isEmpty() ? null : brend);
        stavka.setKolicina(kolicina);
        stavka.setMernaJedinica(MernaJedinica.values()[izborJedinica.getSelectedItemPosition()]);
        stavka.setRokTrajanja(rok);

        new ViewModelProvider(requireParentFragment()).get(EvidencijaViewModel.class).sacuvaj(stavka);
        dismiss();
    }
}