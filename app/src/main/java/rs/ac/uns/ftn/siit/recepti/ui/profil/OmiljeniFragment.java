package rs.ac.uns.ftn.siit.recepti.ui.profil;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.ui.recept.DetaljiReceptaFragment;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.KarticaReceptaAdapter;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Omiljeni recepti prijavljenog korisnika (sekcija 2.2); otvara se sa svog profila.
public class OmiljeniFragment extends Fragment {

    private OmiljeniViewModel viewModel;
    private PrikazStanja stanje;
    private RecyclerView lista;

    public OmiljeniFragment() {
        super(R.layout.fragment_omiljeni);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(OmiljeniViewModel.class);
        stanje = view.findViewById(R.id.stanje);
        lista = view.findViewById(R.id.recepti);

        int kolone = getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
        lista.setLayoutManager(new GridLayoutManager(requireContext(), kolone));
        KarticaReceptaAdapter adapter = new KarticaReceptaAdapter(getViewLifecycleOwner(), recept -> {
            Bundle argumenti = new Bundle();
            argumenti.putString(DetaljiReceptaFragment.ARG_RECEPT_ID, recept.getId());
            NavHostFragment.findNavController(this).navigate(R.id.detaljiReceptaFragment, argumenti);
        });
        lista.setAdapter(adapter);

        stanje.ucitavanje();
        viewModel.getRecepti().observe(getViewLifecycleOwner(), recepti -> {
            if (recepti == null) {
                return;
            }
            adapter.postaviRecepte(recepti);
            lista.setVisibility(recepti.isEmpty() ? View.GONE : View.VISIBLE);
            if (recepti.isEmpty()) {
                stanje.prazno(getString(R.string.omiljeni_prazno));
            } else {
                stanje.sakrij();
            }
        });
        viewModel.getGreska().observe(getViewLifecycleOwner(), greska -> {
            if (greska) {
                lista.setVisibility(View.GONE);
                stanje.greska(getString(R.string.omiljeni_greska_citanja), () -> {
                    stanje.ucitavanje();
                    viewModel.ucitaj();
                });
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.ucitaj();
    }
}
