package rs.ac.uns.ftn.siit.recepti.ui.ocena;

import android.os.Bundle;
import android.view.View;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.ui.recept.DetaljiReceptaViewModel;

// Deo stranice recepta sa prosekom i zvezdicama. Stoji unutar DetaljiReceptaFragment.
public class OcenaReceptaFragment extends Fragment {

    private DetaljiReceptaViewModel detalji;
    private OcenaReceptaViewModel viewModel;
    private TextView prosek;
    private TextView poruka;
    private RatingBar zvezdice;

    public OcenaReceptaFragment() {
        super(R.layout.fragment_ocena_recepta);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // Recept je vec ucitao ekran u kome ovaj deo stoji, pa se koristi njegov ViewModel
        detalji = new ViewModelProvider(requireParentFragment()).get(DetaljiReceptaViewModel.class);
        viewModel = new ViewModelProvider(this).get(OcenaReceptaViewModel.class);
        prosek = view.findViewById(R.id.prosek);
        poruka = view.findViewById(R.id.poruka);
        zvezdice = view.findViewById(R.id.zvezdice);

        zvezdice.setOnRatingBarChangeListener((traka, ocena, odKorisnika) -> {
            // Zvezdice menja i aplikacija kada prikazuje sacuvanu ocenu, i to se ne upisuje
            if (odKorisnika) {
                izabrana((int) ocena);
            }
        });

        detalji.getRecept().observe(getViewLifecycleOwner(), recept -> {
            if (recept != null) {
                viewModel.postavi(recept.getId());
                prikazi();
            }
        });
        viewModel.getMojaOcena().observe(getViewLifecycleOwner(), ocena -> prikazi());
        viewModel.getCuvanje().observe(getViewLifecycleOwner(), this::cuvanje);
    }

    private void izabrana(int ocena) {
        if (viewModel.getKorisnikId() == null) {
            prikazi();
            NavHostFragment.findNavController(this).navigate(R.id.prijavaFragment);
            return;
        }
        // Kada se prst prevuce levo od prve zvezdice, ocena je 0, a najmanja dozvoljena je 1
        if (ocena == 0) {
            prikazi();
            return;
        }
        viewModel.oceni(ocena);
    }

    private void prikazi() {
        Recept recept = detalji.getRecept().getValue();
        if (recept == null) {
            return;
        }
        prosek.setText(recept.getBrojOcena() == 0
                ? getString(R.string.ocena_nema)
                : getString(R.string.ocena_prosek, recept.getProsecnaOcena(), recept.getBrojOcena()));

        String korisnikId = viewModel.getKorisnikId();
        boolean autor = korisnikId != null && korisnikId.equals(recept.getAutorId());
        zvezdice.setVisibility(autor ? View.GONE : View.VISIBLE);

        // Dok se ocena upisuje, ostaju zvezdice koje je korisnik upravo izabrao
        boolean upisuje = viewModel.getCuvanje().getValue() == OcenaReceptaViewModel.Cuvanje.U_TOKU;
        Integer mojaOcena = viewModel.getMojaOcena().getValue();
        zvezdice.setIsIndicator(upisuje || mojaOcena == null);
        if (!upisuje) {
            zvezdice.setRating(mojaOcena == null ? 0 : mojaOcena);
        }

        if (autor) {
            poruka.setText(R.string.ocena_autor);
        } else if (korisnikId == null) {
            poruka.setText(R.string.ocena_gost);
        } else if (mojaOcena == null || mojaOcena == 0) {
            poruka.setText(R.string.ocena_oceni);
        } else {
            poruka.setText(getString(R.string.ocena_moja, mojaOcena));
        }
    }

    private void cuvanje(@Nullable OcenaReceptaViewModel.Cuvanje stanje) {
        if (stanje == OcenaReceptaViewModel.Cuvanje.USPELO) {
            Toast.makeText(requireContext(), R.string.ocena_sacuvana, Toast.LENGTH_SHORT).show();
            detalji.postaviProsek(viewModel.getNoviProsek());
            viewModel.porukaPrikazana();
        } else if (stanje == OcenaReceptaViewModel.Cuvanje.NEUSPELO) {
            Toast.makeText(requireContext(), R.string.ocena_nije_sacuvana, Toast.LENGTH_LONG).show();
            viewModel.porukaPrikazana();
        } else {
            prikazi();
        }
    }
}