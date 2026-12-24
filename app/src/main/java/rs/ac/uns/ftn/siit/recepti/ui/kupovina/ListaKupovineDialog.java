package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

// Forma za novu i za postojecu listu. Otvara se iz KupovinaFragment.
public class ListaKupovineDialog extends DialogFragment {

    private static final String LISTA = "lista";
    private static final String PLANIRANO = "planirano";

    private ListaKupovine lista;
    private EditText unosNaziv;
    private EditText unosPlanirano;
    private CheckBox izborTrajna;
    private TextInputLayout poljeNaziv;
    private TextInputLayout poljePlanirano;
    private Date planirano;

    public static ListaKupovineDialog napravi(ListaKupovine lista) {
        Bundle argumenti = new Bundle();
        argumenti.putSerializable(LISTA, lista);
        ListaKupovineDialog dialog = new ListaKupovineDialog();
        dialog.setArguments(argumenti);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        lista = (ListaKupovine) requireArguments().getSerializable(LISTA);
        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_lista_kupovine, null);
        poljeNaziv = forma.findViewById(R.id.polje_naziv_liste);
        unosNaziv = forma.findViewById(R.id.unos_naziv_liste);
        unosPlanirano = forma.findViewById(R.id.unos_planirano);
        izborTrajna = forma.findViewById(R.id.izbor_trajna);
        poljePlanirano = forma.findViewById(R.id.polje_planirano);

        unosNaziv.setText(lista.getNaziv());
        izborTrajna.setChecked(lista.isTrajna());
        // Posle okretanja telefona vazi izabrani termin, a ne onaj iz baze
        postaviPlanirano(savedInstanceState == null
                ? lista.getPlaniraniDatum()
                : (Date) savedInstanceState.getSerializable(PLANIRANO));

        unosPlanirano.setOnClickListener(v -> izaberiDatum());
        poljePlanirano.setEndIconOnClickListener(v -> postaviPlanirano(null));

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(lista.getId() == null
                        ? R.string.kupovina_nova_lista
                        : R.string.kupovina_izmena_liste)
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.sacuvaj, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Klik se postavlja ovde da se forma ne bi zatvorila kada naziv nije unet
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> sacuvaj());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(PLANIRANO, planirano);
    }

    private void postaviPlanirano(Date termin) {
        planirano = termin;
        unosPlanirano.setText(Datumi.prikaziSaVremenom(termin));
        poljePlanirano.setHelperText(getString(termin != null && termin.before(new Date())
                ? R.string.podsetnik_proslo
                : R.string.podsetnik_pomoc));
    }

    // Prvo se bira datum, a posle njega vreme.
    private void izaberiDatum() {
        LocalDateTime pocetni = planirano == null ? LocalDateTime.now() : Datumi.uLokalno(planirano);
        // Kalendar mesece broji od nule, a LocalDate od jedan
        new DatePickerDialog(requireContext(),
                (kalendar, godina, mesec, dan) ->
                        izaberiVreme(LocalDate.of(godina, mesec + 1, dan), pocetni),
                pocetni.getYear(), pocetni.getMonthValue() - 1, pocetni.getDayOfMonth())
                .show();
    }

    private void izaberiVreme(LocalDate datum, LocalDateTime pocetni) {
        new TimePickerDialog(requireContext(),
                (sat, sati, minuti) ->
                        postaviPlanirano(Datumi.uDatum(datum.atTime(sati, minuti))),
                pocetni.getHour(), pocetni.getMinute(), true)
                .show();
    }

    private void sacuvaj() {
        String naziv = unosNaziv.getText().toString().trim();
        if (naziv.isEmpty()) {
            poljeNaziv.setError(getString(R.string.kupovina_naziv_greska));
            return;
        }
        lista.setNaziv(naziv);
        lista.setPlaniraniDatum(planirano);
        lista.setTrajna(izborTrajna.isChecked());

        new ViewModelProvider(requireParentFragment()).get(ListeKupovineViewModel.class).sacuvaj(lista);
        if (planirano != null) {
            DozvolaAlarma.zatrazi(requireContext());
        }
        dismiss();
    }
}