package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaSifarnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.SifarnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.FilterRecepata;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;

// Izbor filtera za pretragu. Otvara se iz PretragaFragment.
public class FilterDialog extends DialogFragment {

    private static final String OZNAKA = "filteri";
    private static final String IZBOR = "izbor";

    // Redosled u nizu jedinice_vremena
    private static final int MINUTI = 0;
    private static final int SATI = 1;
    private static final int MINUTA_U_SATU = 60;

    private FilterRecepata izbor;
    private EditText unosOd;
    private EditText unosDo;
    private Spinner jedinicaOd;
    private Spinner jedinicaDo;
    private TextInputLayout poljeOd;
    private TextInputLayout poljeDo;

    public static void prikazi(FragmentManager manager) {
        if (manager.findFragmentByTag(OZNAKA) == null) {
            new FilterDialog().show(manager, OZNAKA);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        // Posle okretanja telefona vazi ono sto je vec oznaceno u prozoru
        izbor = savedInstanceState == null
                ? pretraga().getFilter().getValue().kopija()
                : (FilterRecepata) savedInstanceState.getSerializable(IZBOR);
        View forma = requireActivity().getLayoutInflater().inflate(R.layout.dialog_filteri, null);

        popuni(forma.findViewById(R.id.grupa_tip_jela), VrstaSifarnika.TIP_JELA, izbor.getTipoviJela());
        popuni(forma.findViewById(R.id.grupa_tip_obroka), VrstaSifarnika.TIP_OBROKA, izbor.getTipoviObroka());
        popuni(forma.findViewById(R.id.grupa_tip_ishrane), VrstaSifarnika.TIP_ISHRANE, izbor.getTipoviIshrane());
        popuni(forma.findViewById(R.id.grupa_alergeni), VrstaSifarnika.ALERGEN, izbor.getBezAlergena());
        ChipGroup grupaPriprema = forma.findViewById(R.id.grupa_tip_pripreme);
        for (TipPripreme tip : TipPripreme.values()) {
            dodajCip(grupaPriprema, getString(tip.getNazivResId()), tip, izbor.getTipoviPripreme());
        }

        poljeOd = forma.findViewById(R.id.polje_vreme_od);
        poljeDo = forma.findViewById(R.id.polje_vreme_do);
        unosOd = forma.findViewById(R.id.unos_vreme_od);
        unosDo = forma.findViewById(R.id.unos_vreme_do);
        jedinicaOd = forma.findViewById(R.id.jedinica_vreme_od);
        jedinicaDo = forma.findViewById(R.id.jedinica_vreme_do);
        prikaziVreme(unosOd, jedinicaOd, izbor.getNajmanjeMinuta());
        prikaziVreme(unosDo, jedinicaDo, izbor.getNajviseMinuta());

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.filteri)
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.filteri_primeni, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Klik se postavlja ovde da se prozor ne bi zatvorio kada vreme nije ispravno
        ((AlertDialog) requireDialog()).getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> primeni());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(IZBOR, izbor);
    }

    private PretragaViewModel pretraga() {
        return new ViewModelProvider(requireParentFragment()).get(PretragaViewModel.class);
    }

    // Spisak stize iz baze, pa se cipovi dodaju kad stigne.
    private void popuni(ChipGroup grupa, VrstaSifarnika vrsta, Set<String> izabrano) {
        SifarnikRepository.getInstance().getAktivne(vrsta).observe(this, stavke -> {
            grupa.removeAllViews();
            for (SifarnikStavka stavka : stavke) {
                dodajCip(grupa, stavka.getNaziv(), stavka.getId(), izabrano);
            }
        });
    }

    // Klik na cip dodaje vrednost u izbor ili je uklanja iz njega.
    private <T> void dodajCip(ChipGroup grupa, String naziv, T vrednost, Set<T> izabrano) {
        Chip cip = (Chip) LayoutInflater.from(grupa.getContext())
                .inflate(R.layout.item_filter, grupa, false);
        cip.setText(naziv);
        cip.setChecked(izabrano.contains(vrednost));
        cip.setOnCheckedChangeListener((dugme, oznacen) -> {
            if (oznacen) {
                izabrano.add(vrednost);
            } else {
                izabrano.remove(vrednost);
            }
        });
        grupa.addView(cip);
    }

    // Pune sate prikazuje kao sate, a sve ostalo kao minute.
    private void prikaziVreme(EditText unos, Spinner jedinica, @Nullable Integer minuta) {
        if (minuta == null) {
            return;
        }
        boolean puniSati = minuta > 0 && minuta % MINUTA_U_SATU == 0;
        unos.setText(String.valueOf(puniSati ? minuta / MINUTA_U_SATU : minuta));
        jedinica.setSelection(puniSati ? SATI : MINUTI);
    }

    // Prazno polje vraca null, a neispravan unos baca NumberFormatException.
    private Integer procitajVreme(EditText unos, Spinner jedinica) {
        Double broj = Kolicina.procitaj(unos.getText().toString());
        if (broj == null) {
            return null;
        }
        double minuta = jedinica.getSelectedItemPosition() == SATI ? broj * MINUTA_U_SATU : broj;
        // Manje od pola minuta bi se zaokruzilo na nulu
        return (int) Math.max(1, Math.round(minuta));
    }

    private void primeni() {
        poljeOd.setError(null);
        poljeDo.setError(null);
        Integer najmanje;
        Integer najvise;
        try {
            najmanje = procitajVreme(unosOd, jedinicaOd);
        } catch (NumberFormatException e) {
            poljeOd.setError(getString(R.string.evidencija_kolicina_greska));
            return;
        }
        try {
            najvise = procitajVreme(unosDo, jedinicaDo);
        } catch (NumberFormatException e) {
            poljeDo.setError(getString(R.string.evidencija_kolicina_greska));
            return;
        }
        if (najmanje != null && najvise != null && najmanje > najvise) {
            poljeDo.setError(getString(R.string.filteri_vreme_greska));
            return;
        }
        izbor.setNajmanjeMinuta(najmanje);
        izbor.setNajviseMinuta(najvise);
        pretraga().primeni(izbor);
        dismiss();
    }
}