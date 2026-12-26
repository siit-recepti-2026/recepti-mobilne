package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.domain.FilterNamirnica;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.EvidencijaAdapter;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.EvidencijaViewModel;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.IzborNamirniceViewModel;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.StavkaEvidencijeDialog;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;

// Izbor namirnica koje korisnik ima: iz evidencije ili rucno. Otvara se iz PretragaFragment.
public class DostupneNamirniceDialog extends DialogFragment implements EvidencijaAdapter.Akcije {

    private static final String OZNAKA = "dostupne_namirnice";
    private static final String IZBOR = "izbor";
    private static final String FORMA = "forma_evidencije";

    private FilterNamirnica izbor;
    private EvidencijaViewModel evidencija;
    private boolean evidencijaPrazna = true;

    public static void prikazi(FragmentManager manager) {
        if (manager.findFragmentByTag(OZNAKA) == null) {
            new DostupneNamirniceDialog().show(manager, OZNAKA);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        // Posle okretanja telefona vazi ono sto je vec izabrano u prozoru
        izbor = savedInstanceState == null
                ? pocetniIzbor()
                : (FilterNamirnica) savedInstanceState.getSerializable(IZBOR);
        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_dostupne_namirnice, null);
        pripremiEvidenciju(forma);
        pripremiRucniIzbor(forma);
        pripremiNajviseNedostaje(forma);
        pripremiIzvor(forma);

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dostupne_naslov)
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.filteri_primeni,
                        (dialog, dugme) -> pretraga().primeniNamirnice(izbor))
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        osveziDugme();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(IZBOR, izbor);
    }

    @Override
    public void izmeni(StavkaEvidencije stavka) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            StavkaEvidencijeDialog.napravi(stavka).show(getChildFragmentManager(), FORMA);
        }
    }

    @Override
    public void obrisi(StavkaEvidencije stavka) {
        DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.evidencija_obrisi_naslov),
                getString(R.string.evidencija_obrisi_poruka, stavka.getNaziv()),
                R.string.obrisi,
                () -> evidencija.obrisi(stavka));
    }

    private PretragaViewModel pretraga() {
        return new ViewModelProvider(requireParentFragment()).get(PretragaViewModel.class);
    }

    private boolean jePrijavljen() {
        return SesijaKorisnika.getInstance(requireContext()).jePrijavljen();
    }

    private FilterNamirnica pocetniIzbor() {
        FilterNamirnica trenutni = pretraga().getFilterNamirnica();
        if (trenutni != null) {
            return trenutni.kopija();
        }
        FilterNamirnica novi = new FilterNamirnica();
        novi.setIzEvidencije(jePrijavljen());
        return novi;
    }

    private void pripremiIzvor(View forma) {
        View deoEvidencija = forma.findViewById(R.id.deo_evidencija);
        View deoRucno = forma.findViewById(R.id.deo_rucno);
        MaterialButtonToggleGroup izvor = forma.findViewById(R.id.izvor_namirnica);
        izvor.addOnButtonCheckedListener((grupa, id, izabrano) -> {
            if (!izabrano) {
                return;
            }
            boolean izEvidencije = id == R.id.izvor_evidencija;
            if (izEvidencije && !jePrijavljen()) {
                otvoriPrijavu();
                return;
            }
            izbor.setIzEvidencije(izEvidencije);
            deoEvidencija.setVisibility(izEvidencije ? View.VISIBLE : View.GONE);
            deoRucno.setVisibility(izEvidencije ? View.GONE : View.VISIBLE);
            osveziDugme();
        });
        izvor.check(izbor.isIzEvidencije() ? R.id.izvor_evidencija : R.id.izvor_rucno);
    }

    // Evidenciju ima samo prijavljen korisnik.
    private void otvoriPrijavu() {
        NavController navigacija = NavHostFragment.findNavController(this);
        dismiss();
        navigacija.navigate(R.id.prijavaFragment);
    }

    private void pripremiEvidenciju(View forma) {
        evidencija = new ViewModelProvider(this).get(EvidencijaViewModel.class);
        View prazna = forma.findViewById(R.id.dostupne_evidencija_prazna);
        EvidencijaAdapter adapter = new EvidencijaAdapter(this);
        RecyclerView lista = forma.findViewById(R.id.dostupne_lista_evidencija);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        lista.setAdapter(adapter);
        evidencija.getEvidencija().observe(this, stavke -> {
            adapter.postaviStavke(stavke);
            evidencijaPrazna = stavke.isEmpty();
            prazna.setVisibility(evidencijaPrazna ? View.VISIBLE : View.GONE);
            osveziDugme();
        });
    }

    private void pripremiRucniIzbor(View forma) {
        TextView izabrano = forma.findViewById(R.id.dostupne_izabrano);
        View nemaRezultata = forma.findViewById(R.id.dostupne_nema_namirnice);
        izabrano.setText(getString(R.string.dostupne_izabrano, izbor.getIzabrane().size()));

        DostupneNamirniceAdapter adapter = new DostupneNamirniceAdapter(izbor.getIzabrane(), () -> {
            izabrano.setText(getString(R.string.dostupne_izabrano, izbor.getIzabrane().size()));
            osveziDugme();
        });
        RecyclerView lista = forma.findViewById(R.id.dostupne_lista_rucno);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        lista.setAdapter(adapter);

        IzborNamirniceViewModel namirnice =
                new ViewModelProvider(this).get(IzborNamirniceViewModel.class);
        namirnice.getPrikazaneNamirnice().observe(this, prikazane -> {
            adapter.postaviNamirnice(prikazane);
            nemaRezultata.setVisibility(prikazane.isEmpty() ? View.VISIBLE : View.GONE);
        });
        EditText unos = forma.findViewById(R.id.dostupne_unos);
        unos.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable tekst) {
                namirnice.pretrazi(tekst.toString());
            }
        });
    }

    private void pripremiNajviseNedostaje(View forma) {
        TextView tekst = forma.findViewById(R.id.dostupne_najvise);
        Slider klizac = forma.findViewById(R.id.dostupne_klizac);
        tekst.setText(getString(R.string.dostupne_najvise, izbor.getNajviseNedostaje()));
        klizac.setValue(izbor.getNajviseNedostaje());
        klizac.addOnChangeListener((k, vrednost, odKorisnika) -> {
            izbor.setNajviseNedostaje((int) vrednost);
            tekst.setText(getString(R.string.dostupne_najvise, izbor.getNajviseNedostaje()));
        });
    }

    // Bez ijedne namirnice nema sta da se pretrazi, pa je dugme "Primeni" iskljuceno.
    private void osveziDugme() {
        AlertDialog dialog = (AlertDialog) getDialog();
        Button primeni = dialog == null ? null : dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (primeni != null) {
            primeni.setEnabled(izbor.isIzEvidencije()
                    ? !evidencijaPrazna : !izbor.getIzabrane().isEmpty());
        }
    }
}