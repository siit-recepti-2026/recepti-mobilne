package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.DatePickerDialog;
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

import java.time.LocalDate;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.IzborJedinice;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

// Forma za novu i za postojecu stavku evidencije. Otvara se iz NamirniceFragment.
public class StavkaEvidencijeDialog extends DialogFragment {

    private static final String STAVKA = "stavka";
    private static final String ROK = "rok";
    private static final String SKENIRANO = "skenirano";

    private StavkaEvidencije stavka;
    private EditText unosBrend;
    private EditText unosKolicina;
    private EditText unosRok;
    private EditText unosKomada;
    private Spinner izborJedinica;
    private TextInputLayout poljeKolicina;
    private TextInputLayout poljeKomada;
    private TextInputLayout poljeRok;
    private String rok;

    public static StavkaEvidencijeDialog napravi(StavkaEvidencije stavka) {
        Bundle argumenti = new Bundle();
        argumenti.putSerializable(STAVKA, stavka);
        StavkaEvidencijeDialog dialog = new StavkaEvidencijeDialog();
        dialog.setArguments(argumenti);
        return dialog;
    }

    // Za skeniran proizvod: unosi se kolicina jednog pakovanja i broj kupljenih komada.
    public static StavkaEvidencijeDialog napraviSkenirano(StavkaEvidencije stavka) {
        StavkaEvidencijeDialog dialog = napravi(stavka);
        dialog.requireArguments().putBoolean(SKENIRANO, true);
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
        unosKomada = forma.findViewById(R.id.unos_komada);
        poljeKomada = forma.findViewById(R.id.polje_komada);
        poljeRok = forma.findViewById(R.id.polje_rok);

        IzborJedinice.pripremi(izborJedinica, stavka.getMernaJedinica());
        unosBrend.setText(stavka.getBrend());
        unosKolicina.setText(Kolicina.prikazi(stavka.getKolicina()));
        // Posle okretanja telefona vazi izabrani rok, a ne onaj iz baze
        postaviRok(savedInstanceState == null
                ? stavka.getRokTrajanja()
                : savedInstanceState.getString(ROK));

        unosRok.setOnClickListener(v -> otvoriKalendar());
        poljeRok.setEndIconOnClickListener(v -> postaviRok(null));
        if (jeSkenirano()) {
            pripremiZaSkenirano(forma.findViewById(R.id.polje_brend));
        }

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

    private boolean jeSkenirano() {
        return requireArguments().getBoolean(SKENIRANO);
    }

    private EvidencijaViewModel evidencija() {
        return new ViewModelProvider(requireParentFragment()).get(EvidencijaViewModel.class);
    }

    private void pripremiZaSkenirano(View poljeBrend) {
        poljeKomada.setVisibility(View.VISIBLE);
        poljeKolicina.setHelperText(getString(R.string.skeniranje_pakovanje));
        StavkaEvidencije postojeca = evidencija().pronadjiPoBarkodu(stavka.getBarkod());
        if (postojeca != null) {
            // Dodaje se na stavku koja vec ima brend
            poljeBrend.setVisibility(View.GONE);
            poljeRok.setHelperText(getString(R.string.skeniranje_rok_pomoc));
            if (postojeca.getKolicina() != null) {
                poljeKolicina.setHelperText(getString(R.string.skeniranje_vec_imas,
                        Kolicina.prikazi(postojeca.getKolicina()), oznaka(postojeca)));
            }
        }
    }

    private String oznaka(StavkaEvidencije postojeca) {
        return getString(postojeca.getMernaJedinica().getOznakaResId());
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
        poljeKolicina.setError(null);
        poljeKomada.setError(null);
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
        stavka.setMernaJedinica(IzborJedinice.procitaj(izborJedinica));
        stavka.setRokTrajanja(rok);

        if (!jeSkenirano()) {
            evidencija().sacuvaj(stavka);
            dismiss();
        } else if (dodajSkenirano()) {
            dismiss();
        }
    }

    // Vraca false ako unos nije ispravan, pa forma ostaje otvorena.
    private boolean dodajSkenirano() {
        String komada = unosKomada.getText().toString();
        if (komada.isEmpty() || Integer.parseInt(komada) == 0) {
            poljeKomada.setError(getString(R.string.skeniranje_komada_greska));
            return false;
        }
        if (!evidencija().dodajSkenirano(stavka, Integer.parseInt(komada))) {
            poljeKolicina.setError(getString(R.string.skeniranje_jedinica_greska,
                    oznaka(evidencija().pronadjiPoBarkodu(stavka.getBarkod()))));
            return false;
        }
        return true;
    }
}