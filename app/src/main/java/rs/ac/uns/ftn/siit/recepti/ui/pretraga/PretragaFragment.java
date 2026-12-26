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
import java.util.Set;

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
    private MaterialButton dugmeDostupne;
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
        dugmeDostupne = view.findViewById(R.id.dugme_dostupne);
        dugmePonisti = view.findViewById(R.id.dugme_ponisti_filtere);
        brojRezultata = view.findViewById(R.id.broj_rezultata);

        pripremiListu(view.findViewById(R.id.lista_rezultata));
        pripremiUnos(view.findViewById(R.id.unos_pretraga));
        dugmeFilteri.setOnClickListener(v -> FilterDialog.prikazi(getChildFragmentManager()));
        dugmeDostupne.setOnClickListener(v -> DostupneNamirniceDialog.prikazi(getChildFragmentManager()));
        dugmePonisti.setOnClickListener(v -> viewModel.ponisti());

        stanje.ucitavanje();
        viewModel.getRezultati().observe(getViewLifecycleOwner(), this::prikazi);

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
        adapter.postaviRecepte(recepti, viewModel.getNedostaje());
        prikaziDugmad();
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

    private void prikaziDugmad() {
        int filtera = viewModel.getFilter().getValue().brojIzabranih();
        Set<String> dostupne = viewModel.getDostupne();
        dugmeFilteri.setText(filtera == 0 ? getString(R.string.filteri)
                : getString(R.string.filteri_broj, filtera));
        dugmeDostupne.setText(dostupne == null ? getString(R.string.dostupne)
                : getString(R.string.dostupne_broj, dostupne.size()));
        dugmePonisti.setVisibility(filtera == 0 && dostupne == null ? View.GONE : View.VISIBLE);
    }

    private void otvoriRecept(KarticaRecepta recept) {
        Bundle argumenti = new Bundle();
        argumenti.putString(DetaljiReceptaFragment.ARG_RECEPT_ID, recept.getId());
        // SingleTop: dva brza klika na karticu otvaraju samo jedan ekran recepta
        NavHostFragment.findNavController(this).navigate(R.id.detaljiReceptaFragment, argumenti,
                new NavOptions.Builder().setLaunchSingleTop(true).build());
    }
}