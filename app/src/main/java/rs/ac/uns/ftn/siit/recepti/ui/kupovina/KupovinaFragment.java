package rs.ac.uns.ftn.siit.recepti.ui.kupovina;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import java.util.Collections;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Pregled aktivnih lista za kupovinu.
public class KupovinaFragment extends Fragment implements ListeKupovineAdapter.Akcije {

    private static final String FORMA = "forma_liste";

    private ListeKupovineViewModel viewModel;
    private ListeKupovineAdapter adapter;
    private PrikazStanja stanje;

    public KupovinaFragment() {
        super(R.layout.fragment_kupovina);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ListeKupovineViewModel.class);
        stanje = view.findViewById(R.id.stanje_kupovine);
        adapter = new ListeKupovineAdapter(this);

        RecyclerView prikazLista = view.findViewById(R.id.liste_kupovine);
        prikazLista.setLayoutManager(new LinearLayoutManager(requireContext()));
        prikazLista.setAdapter(adapter);

        stanje.ucitavanje();
        viewModel.getAktivne().observe(getViewLifecycleOwner(), this::prikazi);

        view.findViewById(R.id.dugme_nova_lista).setOnClickListener(v ->
                otvoriFormu(new ListaKupovine()));
    }

    private void prikazi(@Nullable List<ListaKupovine> liste) {
        if (liste == null) {
            adapter.postaviListe(Collections.emptyList());
            stanje.prazno(getString(R.string.kupovina_greska));
            return;
        }
        adapter.postaviListe(liste);
        if (liste.isEmpty()) {
            stanje.prazno(getString(R.string.kupovina_prazno));
        } else {
            stanje.sakrij();
        }
    }

    @Override
    public void otvori(ListaKupovine lista) {
        NavHostFragment.findNavController(this).navigate(R.id.listaKupovineFragment,
                ListaKupovineFragment.argumenti(lista.getId()),
                new NavOptions.Builder().setLaunchSingleTop(true).build());
    }
    @Override
    public void izmeni(ListaKupovine lista) {
        otvoriFormu(lista);
    }

    @Override
    public void obrisi(ListaKupovine lista) {
        DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.kupovina_obrisi_naslov),
                getString(R.string.kupovina_obrisi_poruka, lista.getNaziv()),
                R.string.obrisi,
                () -> viewModel.obrisi(lista));
    }

    private void otvoriFormu(ListaKupovine lista) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            ListaKupovineDialog.napravi(lista).show(getChildFragmentManager(), FORMA);
        }
    }
}