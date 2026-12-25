package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.Collections;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.IzborNamirniceDialog;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Jedna lista za kupovinu i namirnice na njoj.
public class ListaKupovineFragment extends Fragment implements StavkeKupovineAdapter.Akcije {

    private static final String LISTA_ID = "listaId";
    private static final String FORMA = "forma_stavke";
    private static final int TRAJANJE_PORUKE_MS = 6000;

    private ListaKupovineViewModel viewModel;
    private StavkeKupovineAdapter adapter;
    private PrikazStanja stanje;
    private View zaglavlje;
    private TextView naziv;
    private TextView napredak;
    private View dugmeSveKupljeno;
    private View dugmeArhiviraj;
    private View dugmadArhive;
    private View dugmeDodaj;

    public ListaKupovineFragment() {
        super(R.layout.fragment_lista_kupovine);
    }

    public static Bundle argumenti(String listaId) {
        Bundle argumenti = new Bundle();
        argumenti.putString(LISTA_ID, listaId);
        return argumenti;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ListaKupovineViewModel.class);
        stanje = view.findViewById(R.id.stanje_liste);
        zaglavlje = view.findViewById(R.id.zaglavlje_liste);
        naziv = view.findViewById(R.id.zaglavlje_naziv);
        napredak = view.findViewById(R.id.zaglavlje_napredak);
        dugmeSveKupljeno = view.findViewById(R.id.dugme_sve_kupljeno);
        dugmeArhiviraj = view.findViewById(R.id.dugme_arhiviraj);
        dugmadArhive = view.findViewById(R.id.dugmad_arhive);
        dugmeDodaj = view.findViewById(R.id.dugme_dodaj_stavku);
        adapter = new StavkeKupovineAdapter(this);

        RecyclerView prikazStavki = view.findViewById(R.id.stavke_kupovine);
        prikazStavki.setLayoutManager(new LinearLayoutManager(requireContext()));
        prikazStavki.setAdapter(adapter);

        stanje.ucitavanje();
        viewModel.getLista(requireArguments().getString(LISTA_ID))
                .observe(getViewLifecycleOwner(), this::prikazi);
        // Boja brendirane namirnice se zna tek kad se ucita spisak namirnica
        viewModel.getNamirnice().observe(getViewLifecycleOwner(),
                namirnice -> adapter.notifyDataSetChanged());

        dugmeSveKupljeno.setOnClickListener(v ->
                javiAkoJeArhivirana(viewModel.oznaciSveKaoKupljeno()));
        dugmeArhiviraj.setOnClickListener(v -> {
            viewModel.arhiviraj();
            javiAkoJeArhivirana(true);
        });
        view.findViewById(R.id.dugme_aktiviraj).setOnClickListener(v -> viewModel.aktivirajPonovo());
        view.findViewById(R.id.dugme_nova_od_stare).setOnClickListener(v -> {
            // Brz dupli klik bi napravio dve liste
            v.setEnabled(false);
            napraviNovu();
        });
        dugmeDodaj.setOnClickListener(v -> IzborNamirniceDialog.prikazi(getChildFragmentManager()));
        IzborNamirniceDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(),
                this::dodaj);
    }

    private void prikazi(@Nullable ListaKupovine lista) {
        zaglavlje.setVisibility(lista == null ? View.GONE : View.VISIBLE);
        boolean moguIzmene = lista != null && !lista.isArhivirana();
        dugmeDodaj.setVisibility(moguIzmene ? View.VISIBLE : View.GONE);
        if (lista == null) {
            adapter.postaviStavke(Collections.emptyList(), true);
            stanje.prazno(getString(R.string.stavke_nedostupno));
            return;
        }

        int ukupno = lista.getStavke().size();
        int kupljeno = lista.brojKupljenih();
        naziv.setText(lista.getNaziv());
        napredak.setText(getString(R.string.kupovina_napredak, kupljeno, ukupno));
        napredak.setVisibility(ukupno == 0 ? View.GONE : View.VISIBLE);
        // Dugme ima smisla samo dok ima necega sto nije kupljeno
        dugmeSveKupljeno.setVisibility(
                moguIzmene && kupljeno < ukupno ? View.VISIBLE : View.GONE);
        dugmeArhiviraj.setVisibility(moguIzmene ? View.VISIBLE : View.GONE);
        dugmadArhive.setVisibility(moguIzmene ? View.GONE : View.VISIBLE);

        adapter.postaviStavke(lista.getStavke(), !moguIzmene);
        if (ukupno == 0) {
            stanje.prazno(getString(moguIzmene
                    ? R.string.stavke_prazno
                    : R.string.kupovina_bez_namirnica));
        } else {
            stanje.sakrij();
        }
    }

    private void dodaj(Namirnica namirnica) {
        StavkaKupovine stavka = new StavkaKupovine();
        stavka.setNamirnicaId(namirnica.getId());
        stavka.setNaziv(namirnica.getNaziv());
        stavka.setMernaJedinica(namirnica.getMernaJedinica());
        otvoriFormu(stavka);
    }

    @Override
    public void oznaci(StavkaKupovine stavka, boolean kupljeno) {
        javiAkoJeArhivirana(viewModel.oznaci(stavka, kupljeno));
    }

    @Override
    public void izmeni(StavkaKupovine stavka) {
        otvoriFormu(stavka);
    }

    @Override
    public void obrisi(StavkaKupovine stavka) {
        DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.evidencija_obrisi_naslov),
                getString(R.string.stavke_obrisi_poruka, stavka.getNaziv()),
                R.string.obrisi,
                () -> javiAkoJeArhivirana(viewModel.obrisi(stavka)));
    }

    private void javiAkoJeArhivirana(boolean arhivirana) {
        if (arhivirana) {
            Snackbar.make(requireView(), R.string.arhiva_arhivirana, TRAJANJE_PORUKE_MS)
                    .setAnchorView(requireActivity().findViewById(R.id.donja_navigacija))
                    .setAction(R.string.arhiva_ponisti, v -> viewModel.ponistiArhiviranje())
                    .show();
        }
    }

    private void napraviNovu() {
        String novaId = viewModel.napraviNovuOdOve();
        if (novaId == null) {
            return;
        }
        Toast.makeText(requireContext(), R.string.arhiva_nova_napravljena, Toast.LENGTH_SHORT).show();
        // Stara lista se sklanja, da strelica nazad vodi na pregled lista
        NavHostFragment.findNavController(this).navigate(R.id.listaKupovineFragment,
                argumenti(novaId),
                new NavOptions.Builder().setPopUpTo(R.id.kupovinaFragment, false).build());
    }

    private void otvoriFormu(StavkaKupovine stavka) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            StavkaKupovineDialog.napravi(stavka).show(getChildFragmentManager(), FORMA);
        }
    }
}