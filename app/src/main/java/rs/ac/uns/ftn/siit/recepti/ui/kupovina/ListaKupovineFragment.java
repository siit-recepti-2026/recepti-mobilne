package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

    private ListaKupovineViewModel viewModel;
    private StavkeKupovineAdapter adapter;
    private PrikazStanja stanje;
    private View zaglavlje;
    private TextView naziv;
    private TextView napredak;
    private View dugmeSveKupljeno;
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

        dugmeSveKupljeno.setOnClickListener(v -> viewModel.oznaciSveKaoKupljeno());
        dugmeDodaj.setOnClickListener(v -> IzborNamirniceDialog.prikazi(getChildFragmentManager()));
        IzborNamirniceDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(),
                this::dodaj);
    }

    private void prikazi(@Nullable ListaKupovine lista) {
        zaglavlje.setVisibility(lista == null ? View.GONE : View.VISIBLE);
        dugmeDodaj.setVisibility(lista == null ? View.GONE : View.VISIBLE);
        if (lista == null) {
            adapter.postaviStavke(Collections.emptyList());
            stanje.prazno(getString(R.string.stavke_nedostupno));
            return;
        }

        int ukupno = lista.getStavke().size();
        int kupljeno = lista.brojKupljenih();
        naziv.setText(lista.getNaziv());
        napredak.setText(getString(R.string.kupovina_napredak, kupljeno, ukupno));
        napredak.setVisibility(ukupno == 0 ? View.GONE : View.VISIBLE);
        // Dugme ima smisla samo dok ima necega sto nije kupljeno
        dugmeSveKupljeno.setVisibility(kupljeno == ukupno ? View.GONE : View.VISIBLE);

        adapter.postaviStavke(lista.getStavke());
        if (ukupno == 0) {
            stanje.prazno(getString(R.string.stavke_prazno));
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
        stavka.setKupljeno(kupljeno);
        viewModel.sacuvaj(stavka);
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
                () -> viewModel.obrisi(stavka));
    }

    private void otvoriFormu(StavkaKupovine stavka) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            StavkaKupovineDialog.napravi(stavka).show(getChildFragmentManager(), FORMA);
        }
    }
}