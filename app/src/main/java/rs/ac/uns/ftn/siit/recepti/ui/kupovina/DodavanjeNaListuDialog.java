package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.ViewGroup;
import com.google.android.material.color.MaterialColors;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;


import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.DostupnostNamirnica;
import rs.ac.uns.ftn.siit.recepti.domain.Kolicina;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.EvidencijaViewModel;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;
import rs.ac.uns.ftn.siit.recepti.util.Datumi;

// Izbor sastojaka recepta i liste za kupovinu na koju se dodaju. Otvara se sa detalja recepta.
public class DodavanjeNaListuDialog extends DialogFragment {

    private static final String OZNAKA = "dodavanje_na_listu";
    private static final String NAZIV_RECEPTA = "naziv_recepta";
    private static final String SASTOJCI = "sastojci";
    private static final String IZABRANI = "izabrani";
    private static final String LISTA_ID = "lista_id";
    // Oznaka za "Nova lista" u padajucem izboru
    private static final String NOVA_LISTA = "";
    private static final int MAX_NAZIV_LISTE = 100;

    private ListeKupovineViewModel liste;
    private List<StavkaRecepta> sastojci;
    private boolean[] izabrani;
    private final List<CheckBox> polja = new ArrayList<>();
    private List<ListaKupovine> aktivneListe = new ArrayList<>();
    // null dok liste ne stignu iz baze
    private String listaId;

    private TextView tekstIzabrano;
    private Spinner izborListe;
    private TextInputLayout poljeNaziv;
    private EditText unosNaziv;

    // sastojci: sa kolicinama vec preracunatim za izabrani broj osoba
    public static void prikazi(FragmentManager manager, String nazivRecepta,
                               List<StavkaRecepta> sastojci) {
        if (manager.findFragmentByTag(OZNAKA) != null) {
            return;
        }
        Bundle argumenti = new Bundle();
        argumenti.putString(NAZIV_RECEPTA, nazivRecepta);
        argumenti.putSerializable(SASTOJCI, new ArrayList<>(sastojci));
        DodavanjeNaListuDialog dialog = new DodavanjeNaListuDialog();
        dialog.setArguments(argumenti);
        dialog.show(manager, OZNAKA);
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        liste = new ViewModelProvider(this).get(ListeKupovineViewModel.class);
        sastojci = (List<StavkaRecepta>) requireArguments().getSerializable(SASTOJCI);
        izabrani = new boolean[sastojci.size()];
        if (savedInstanceState != null) {
            // Posle okretanja telefona vazi ono sto je vec izabrano u prozoru
            izabrani = savedInstanceState.getBooleanArray(IZABRANI);
            listaId = savedInstanceState.getString(LISTA_ID);
        }

        View forma = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_dodavanje_na_listu, null);
        tekstIzabrano = forma.findViewById(R.id.na_listu_izabrano);
        izborListe = forma.findViewById(R.id.na_listu_izbor_liste);
        poljeNaziv = forma.findViewById(R.id.na_listu_polje_naziv);
        unosNaziv = forma.findViewById(R.id.na_listu_unos_naziv);

        pripremiSastojke(forma);
        pripremiListe();
        if (savedInstanceState == null) {
            izaberiSve();
            String naziv = requireArguments().getString(NAZIV_RECEPTA);
            unosNaziv.setText(naziv.substring(0, Math.min(naziv.length(), MAX_NAZIV_LISTE)));
        }

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.na_listu_naslov)
                .setView(forma)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.na_listu_dodaj, null)
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Klik se postavlja ovde da se prozor ne bi zatvorio kada naziv nije unet
        dugmeDodaj().setOnClickListener(v -> dodaj());
        osveziIzabrano();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBooleanArray(IZABRANI, izabrani);
        outState.putString(LISTA_ID, listaId);
    }

    // Sastojci

    private void pripremiSastojke(View forma) {
        LinearLayout spisak = forma.findViewById(R.id.na_listu_sastojci);
        polja.clear();
        for (int i = 0; i < sastojci.size(); i++) {
            int redni = i;
            StavkaRecepta sastojak = sastojci.get(i);
            CheckBox polje = (CheckBox) LayoutInflater.from(spisak.getContext())
                    .inflate(R.layout.item_dostupna_namirnica, spisak, false);
            polje.setText(opis(sastojak));
            Namirnica namirnica = NamirnicaRepository.getInstance()
                    .pronadjiPoId(sastojak.getNamirnicaId());
            if (namirnica != null) {
                PrikazBrenda.oboji(polje, namirnica, polje.getTextColors());
            }
            polje.setChecked(izabrani[i]);
            polje.setOnCheckedChangeListener((dugme, oznaceno) -> {
                izabrani[redni] = oznaceno;
                osveziIzabrano();
            });
            polja.add(polje);
            spisak.addView(polje);
        }

        forma.findViewById(R.id.na_listu_sve).setOnClickListener(v -> izaberiSve());
        View dugmeNemam = forma.findViewById(R.id.na_listu_nemam);
        dugmeNemam.setEnabled(false);
        new ViewModelProvider(this).get(EvidencijaViewModel.class).getEvidencija()
                .observe(this, evidencija -> {
                    dugmeNemam.setEnabled(true);
                    dugmeNemam.setOnClickListener(v -> izaberiStoNemam(evidencija));
                });
    }

    private String opis(StavkaRecepta sastojak) {
        if (sastojak.getKolicina() == null) {
            return sastojak.getNaziv();
        }
        return getString(R.string.na_listu_sastojak, Kolicina.prikazi(sastojak.getKolicina()),
                getString(sastojak.getMernaJedinica().getOznakaResId()), sastojak.getNaziv());
    }

    private void izaberiSve() {
        for (CheckBox polje : polja) {
            polje.setChecked(true);
        }
    }

    private void izaberiStoNemam(List<StavkaEvidencije> evidencija) {
        Set<String> dostupne = DostupnostNamirnica.izEvidencije(evidencija, LocalDate.now());
        boolean imaSve = true;
        for (int i = 0; i < polja.size(); i++) {
            boolean nedostaje = DostupnostNamirnica.nedostaje(sastojci.get(i).getNamirnicaId(), dostupne);
            polja.get(i).setChecked(nedostaje);
            imaSve = imaSve && !nedostaje;
        }
        if (imaSve) {
            Toast.makeText(requireContext(), R.string.kartica_imas_sve, Toast.LENGTH_SHORT).show();
        }
    }

    private List<StavkaRecepta> izabraniSastojci() {
        List<StavkaRecepta> rezultat = new ArrayList<>();
        for (int i = 0; i < izabrani.length; i++) {
            if (izabrani[i]) {
                rezultat.add(sastojci.get(i));
            }
        }
        return rezultat;
    }

    private void osveziIzabrano() {
        int broj = izabraniSastojci().size();
        tekstIzabrano.setText(getString(R.string.dostupne_izabrano, broj));
        Button dugme = dugmeDodaj();
        if (dugme != null) {
            // Dok liste ne stignu, ne zna se na koju se dodaje
            dugme.setEnabled(broj > 0 && listaId != null);
        }
    }

    @Nullable
    private Button dugmeDodaj() {
        AlertDialog dialog = (AlertDialog) getDialog();
        return dialog == null ? null : dialog.getButton(AlertDialog.BUTTON_POSITIVE);
    }

    // Liste za kupovinu

    private void pripremiListe() {
        liste.getAktivne().observe(this, aktivne -> {
            aktivneListe = aktivne == null ? new ArrayList<>() : aktivne;
            // Kad liste prvi put stignu, bira se najnovija
            if (listaId == null || (!NOVA_LISTA.equals(listaId) && izabranaLista() == null)) {
                listaId = aktivneListe.isEmpty() ? NOVA_LISTA : aktivneListe.get(0).getId();
            }
            prikaziListe();
            osveziIzabrano();
        });
        izborListe.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> izbor, View red, int pozicija, long id) {
                listaId = pozicija < aktivneListe.size()
                        ? aktivneListe.get(pozicija).getId() : NOVA_LISTA;
                prikaziNaziv();
            }

            @Override
            public void onNothingSelected(AdapterView<?> izbor) {
            }
        });
    }

    // Prvo postojece liste, a na kraju "Nova lista".
    private void prikaziListe() {
        List<String> nazivi = new ArrayList<>();
        int izabrana = aktivneListe.size();
        for (int i = 0; i < aktivneListe.size(); i++) {
            nazivi.add(nazivZaIzbor(aktivneListe.get(i)));
            if (aktivneListe.get(i).getId().equals(listaId)) {
                izabrana = i;
            }
        }
        nazivi.add(getString(R.string.na_listu_nova));
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(requireContext(),
                android.R.layout.simple_spinner_item, nazivi) {
            // Poslednja stavka pravi novu listu, pa ima drugu pozadinu i podebljana je.
            // Red se ponovo koristi, pa se i ostalima uvek postavlja izgled.
            @Override
            public View getDropDownView(int pozicija, @Nullable View red, @NonNull ViewGroup roditelj) {
                View stavka = super.getDropDownView(pozicija, red, roditelj);
                boolean nova = pozicija == getCount() - 1;
                stavka.setBackgroundColor(nova ? MaterialColors.getColor(stavka,
                        com.google.android.material.R.attr.colorSecondaryContainer) : Color.TRANSPARENT);
                ((TextView) stavka).setTypeface(null, nova ? Typeface.BOLD : Typeface.NORMAL);
                return stavka;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        izborListe.setAdapter(adapter);
        izborListe.setSelection(izabrana);
        prikaziNaziv();
    }

    // Dve liste mogu da imaju isti naziv, pa im se dodaje kada su napravljene.
    private String nazivZaIzbor(ListaKupovine lista) {
        for (ListaKupovine druga : aktivneListe) {
            if (druga != lista && druga.getNaziv().equals(lista.getNaziv())) {
                return getString(R.string.na_listu_isti_naziv, lista.getNaziv(),
                        Datumi.prikaziSaVremenom(lista.getDatumKreiranja()));
            }
        }
        return lista.getNaziv();
    }

    private void prikaziNaziv() {
        poljeNaziv.setVisibility(NOVA_LISTA.equals(listaId) ? View.VISIBLE : View.GONE);
    }

    @Nullable
    private ListaKupovine izabranaLista() {
        for (ListaKupovine lista : aktivneListe) {
            if (lista.getId().equals(listaId)) {
                return lista;
            }
        }
        return null;
    }

    private void dodaj() {
        ListaKupovine lista = izabranaLista();
        String naziv = lista != null ? lista.getNaziv() : unosNaziv.getText().toString().trim();
        if (naziv.isEmpty()) {
            poljeNaziv.setError(getString(R.string.kupovina_naziv_greska));
            return;
        }
        String id = lista != null
                ? liste.dodajSastojke(lista, izabraniSastojci())
                : liste.napraviOdSastojaka(naziv, izabraniSastojci());
        if (id == null) {
            Toast.makeText(requireContext(), R.string.na_listu_puna, Toast.LENGTH_LONG).show();
            return;
        }
        javiDodato(naziv, id);
        dismiss();
    }

    private void javiDodato(String naziv, String id) {
        NavController navigacija = NavHostFragment.findNavController(this);
        Snackbar poruka = Snackbar.make(requireParentFragment().requireView(),
                        getString(R.string.na_listu_dodato, naziv), Snackbar.LENGTH_LONG)
                .setAnchorView(requireActivity().findViewById(R.id.donja_navigacija))
                .setAction(R.string.na_listu_otvori, v -> navigacija.navigate(
                        R.id.listaKupovineFragment, ListaKupovineFragment.argumenti(id)));
        // Donja traka se vraca tek kad se tastatura zatvori, pa poruka mora da prati njeno mesto
        poruka.setAnchorViewLayoutListenerEnabled(true);
        poruka.show();
    }
}