package rs.ac.uns.ftn.siit.recepti.ui.pretraga;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.navigation.NavOptions;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.KarticaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.FilterRecepata;
import rs.ac.uns.ftn.siit.recepti.ui.recept.DetaljiReceptaFragment;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.KarticaReceptaAdapter;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Pretraga recepata po nazivu i filterima. Dostupna je i bez prijave.
public class PretragaFragment extends Fragment {

    private PretragaViewModel viewModel;
    private KarticaReceptaAdapter adapter;
    private PrikazStanja stanje;
    private MaterialButton dugmeFilteri;
    private View dugmePonisti;
    private TextView brojRezultata;

    public PretragaFragment() {
        super(R.layout.fragment_pretraga);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PretragaViewModel.class);
        stanje = view.findViewById(R.id.stanje_pretrage);
        dugmeFilteri = view.findViewById(R.id.dugme_filteri);
        dugmePonisti = view.findViewById(R.id.dugme_ponisti_filtere);
        brojRezultata = view.findViewById(R.id.broj_rezultata);

        pripremiListu(view.findViewById(R.id.lista_rezultata));
        pripremiUnos(view.findViewById(R.id.unos_pretraga));
        dugmeFilteri.setOnClickListener(v -> FilterDialog.prikazi(getChildFragmentManager()));
        dugmePonisti.setOnClickListener(v -> viewModel.primeni(new FilterRecepata()));

        stanje.ucitavanje();
        viewModel.getRezultati().observe(getViewLifecycleOwner(), this::prikazi);
        viewModel.getFilter().observe(getViewLifecycleOwner(), this::prikaziFilter);
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.ucitaj();
    }

    private void pripremiListu(RecyclerView lista) {
        // Na tabletu ima mesta za dve kartice u redu
        int kolone = getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
        lista.setLayoutManager(new GridLayoutManager(requireContext(), kolone));
        adapter = new KarticaReceptaAdapter(getViewLifecycleOwner(), this::otvoriRecept);
        lista.setAdapter(adapter);
    }

    private void pripremiUnos(EditText unos) {
        unos.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable tekst) {
                viewModel.pretrazi(tekst.toString());
            }
        });
    }

    private void prikazi(List<KarticaRecepta> recepti) {
        adapter.postaviRecepte(recepti);
        brojRezultata.setText(getString(R.string.pretraga_broj, recepti.size()));
        if (!viewModel.imaRecepata()) {
            stanje.greska(getString(R.string.pretraga_nedostupno), () -> {
                stanje.ucitavanje();
                viewModel.ucitaj();
            });
        } else if (recepti.isEmpty()) {
            stanje.prazno(getString(R.string.pretraga_nema_rezultata));
        } else {
            stanje.sakrij();
        }
    }

    private void prikaziFilter(FilterRecepata filter) {
        int broj = filter.brojIzabranih();
        dugmeFilteri.setText(broj == 0 ? getString(R.string.filteri)
                : getString(R.string.filteri_broj, broj));
        dugmePonisti.setVisibility(broj == 0 ? View.GONE : View.VISIBLE);
    }

    private void otvoriRecept(KarticaRecepta recept) {
        Bundle argumenti = new Bundle();
        argumenti.putString(DetaljiReceptaFragment.ARG_RECEPT_ID, recept.getId());
        // SingleTop: dva brza klika na karticu otvaraju samo jedan ekran recepta
        NavHostFragment.findNavController(this).navigate(R.id.detaljiReceptaFragment, argumenti,
                new NavOptions.Builder().setLaunchSingleTop(true).build());
    }
}