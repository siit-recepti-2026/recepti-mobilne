package rs.ac.uns.ftn.siit.recepti.ui.komentari;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.Collections;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;
import rs.ac.uns.ftn.siit.recepti.domain.StavkaDiskusije;
import rs.ac.uns.ftn.siit.recepti.ui.profil.ProfilFragment;
import rs.ac.uns.ftn.siit.recepti.ui.recept.DetaljiReceptaViewModel;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;

// Deo stranice recepta sa komentarima. Stoji unutar DetaljiReceptaFragment.
public class DiskusijaFragment extends Fragment implements DiskusijaAdapter.Akcije {

    private DiskusijaViewModel viewModel;
    private DiskusijaAdapter adapter;
    private TextView naslov;
    private TextView poruka;
    private MaterialButtonToggleGroup redosled;

    public DiskusijaFragment() {
        super(R.layout.fragment_diskusija);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(DiskusijaViewModel.class);
        naslov = view.findViewById(R.id.diskusija_naslov);
        poruka = view.findViewById(R.id.diskusija_poruka);
        redosled = view.findViewById(R.id.diskusija_redosled);

        adapter = new DiskusijaAdapter(this);
        RecyclerView lista = view.findViewById(R.id.komentari);
        lista.setAdapter(adapter);

        view.findViewById(R.id.dugme_novi_komentar).setOnClickListener(v -> {
            if (prijavljen()) {
                otvori(KomentarDialog.novi());
            }
        });
        redosled.check(viewModel.isNajnovijiPrvo() ? R.id.redosled_najnoviji : R.id.redosled_najstariji);
        redosled.addOnButtonCheckedListener((grupa, dugme, izabrano) -> {
            if (izabrano) {
                viewModel.setNajnovijiPrvo(dugme == R.id.redosled_najnoviji);
            }
        });

        new ViewModelProvider(requireParentFragment()).get(DetaljiReceptaViewModel.class)
                .getRecept().observe(getViewLifecycleOwner(), recept -> {
                    if (recept != null) {
                        viewModel.postavi(recept.getId());
                    }
                });
        viewModel.getStavke().observe(getViewLifecycleOwner(), this::prikazi);
        viewModel.getSlikeAutora().observe(getViewLifecycleOwner(), adapter::postaviSlikeAutora);
        viewModel.getSesija().observe(getViewLifecycleOwner(),
                sesija -> adapter.postaviKorisnika(viewModel.getKorisnikId()));
        viewModel.getBrisanjeNeuspelo().observe(getViewLifecycleOwner(), neuspelo -> {
            if (neuspelo) {
                Toast.makeText(requireContext(), R.string.komentar_nije_obrisan, Toast.LENGTH_LONG).show();
                viewModel.porukaBrisanjaPrikazana();
            }
        });
    }

    private void prikazi(@Nullable List<StavkaDiskusije> stavke) {
        poruka.setText(stavke == null ? R.string.diskusija_nedostupna : R.string.diskusija_prazna);
        if (stavke == null) {
            stavke = Collections.emptyList();
        }
        adapter.postaviStavke(stavke);

        int ukupno = 0;
        for (StavkaDiskusije stavka : stavke) {
            if (!stavka.jeOdgovor()) {
                ukupno += 1 + stavka.getBrojOdgovora();
            }
        }
        naslov.setText(ukupno == 0
                ? getString(R.string.diskusija_naslov)
                : getString(R.string.diskusija_naslov_broj, ukupno));
        poruka.setVisibility(ukupno == 0 ? View.VISIBLE : View.GONE);
        redosled.setVisibility(ukupno == 0 ? View.GONE : View.VISIBLE);
    }

    // Diskusiju cita i gost, a za sve ostalo se salje na prijavu
    private boolean prijavljen() {
        if (viewModel.getKorisnikId() != null) {
            return true;
        }
        NavHostFragment.findNavController(this).navigate(R.id.prijavaFragment);
        return false;
    }

    private void otvori(KomentarDialog dialog) {
        dialog.show(getChildFragmentManager(), "komentar");
    }

    @Override
    public void otvoriProfil(Komentar komentar) {
        if (prijavljen()) {
            Bundle argumenti = new Bundle();
            argumenti.putString(ProfilFragment.ARG_KORISNIK_ID, komentar.getAutorId());
            NavHostFragment.findNavController(this).navigate(R.id.profilKorisnikaFragment, argumenti);
        }
    }

    @Override
    public void odgovori(Komentar komentar) {
        if (prijavljen()) {
            otvori(KomentarDialog.odgovor(komentar));
        }
    }

    @Override
    public void izmeni(Komentar komentar) {
        otvori(KomentarDialog.izmena(komentar));
    }

    @Override
    public void obrisi(StavkaDiskusije stavka) {
        String pitanje = stavka.getBrojOdgovora() == 0
                ? getString(R.string.komentar_brisanje)
                : getString(R.string.komentar_brisanje_odgovori, stavka.getBrojOdgovora());
        DijalogPotvrde.prikazi(requireContext(), getString(R.string.komentar_brisanje_naslov), pitanje,
                R.string.obrisi, () -> viewModel.obrisi(stavka.getKomentar().getId()));
    }

    @Override
    public void promeniPrikazOdgovora(Komentar komentar) {
        viewModel.promeniPrikazOdgovora(komentar.getId());
    }
}