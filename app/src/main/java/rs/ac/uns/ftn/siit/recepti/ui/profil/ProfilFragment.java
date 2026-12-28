package rs.ac.uns.ftn.siit.recepti.ui.profil;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.ui.lokacija.IzborLokacijeDialog;
import rs.ac.uns.ftn.siit.recepti.ui.nalog.PromenaLozinkeDialog;
import rs.ac.uns.ftn.siit.recepti.ui.recept.DetaljiReceptaFragment;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.KarticaReceptaAdapter;
import rs.ac.uns.ftn.siit.recepti.ui.lokacija.PrikazLokacije;
import rs.ac.uns.ftn.siit.recepti.ui.slike.IzborSlike;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Bez argumenta prikazuje profil prijavljenog korisnika, a sa ARG_KORISNIK_ID tudji profil.
public class ProfilFragment extends Fragment {

    public static final String ARG_KORISNIK_ID = "korisnikId";

    private ProfilViewModel viewModel;
    private final IzborSlike izborSlike = new IzborSlike(this, uri ->
            viewModel.promeniSliku(requireContext(), uri));
    private boolean svoj;

    private PrikazStanja stanje;
    private View sadrzaj;
    private ShapeableImageView slika;
    private TextView korisnickoIme;
    private View oznakaAdmin;
    private View dugmeAdmin;
    private TextView brojRecepata;
    private TextView region;
    private TextView biografija;
    private View odeljakBiografija;
    private String prikazanaSlikaId;

    public ProfilFragment() {
        super(R.layout.fragment_profil);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ProfilViewModel.class);
        prikazanaSlikaId = null;

        stanje = view.findViewById(R.id.stanje);
        sadrzaj = view.findViewById(R.id.sadrzaj);
        slika = view.findViewById(R.id.slika);
        korisnickoIme = view.findViewById(R.id.korisnicko_ime);
        oznakaAdmin = view.findViewById(R.id.oznaka_admin);
        dugmeAdmin = view.findViewById(R.id.dugme_admin);
        brojRecepata = view.findViewById(R.id.broj_recepata);
        region = view.findViewById(R.id.region);
        biografija = view.findViewById(R.id.biografija);
        odeljakBiografija = view.findViewById(R.id.odeljak_biografija);

        String mojId = SesijaKorisnika.getInstance(requireContext()).getKorisnikId();
        String trazeniId = getArguments() == null ? null : getArguments().getString(ARG_KORISNIK_ID);
        String uid = trazeniId != null ? trazeniId : mojId;
        if (uid == null) {
            stanje.prazno(getString(R.string.profil_nedostupan));
            return;
        }
        svoj = uid.equals(mojId);

        if (svoj) {
            View dugmeSlika = view.findViewById(R.id.dugme_slika);
            View dugmeRegion = view.findViewById(R.id.dugme_region);
            View dugmeBiografija = view.findViewById(R.id.dugme_biografija);
            dugmeSlika.setVisibility(View.VISIBLE);
            dugmeRegion.setVisibility(View.VISIBLE);
            dugmeBiografija.setVisibility(View.VISIBLE);
            dugmeSlika.setOnClickListener(v -> izborSlike.prikazi());
            slika.setOnClickListener(v -> izborSlike.prikazi());
            dugmeRegion.setOnClickListener(v -> {
                Korisnik k = viewModel.getProfil().getValue();
                IzborLokacijeDialog.prikazi(getChildFragmentManager(), k != null && k.getRegion() != null);
            });
            dugmeBiografija.setOnClickListener(v -> izmeniBiografiju());
            View dugmeDodajRecept = view.findViewById(R.id.dugme_dodaj_recept);
            dugmeDodajRecept.setVisibility(View.VISIBLE);
            dugmeDodajRecept.setOnClickListener(v ->
                    NavHostFragment.findNavController(this).navigate(R.id.formaReceptaFragment));
            IzborLokacijeDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(),
                    lokacija -> viewModel.izmeniRegion(lokacija));
            View dugmeOmiljeni = view.findViewById(R.id.dugme_omiljeni);
            dugmeOmiljeni.setVisibility(View.VISIBLE);
            dugmeOmiljeni.setOnClickListener(v ->
                    NavHostFragment.findNavController(this).navigate(R.id.omiljeniFragment));
            View dugmeLozinka = view.findViewById(R.id.dugme_lozinka);
            dugmeLozinka.setVisibility(View.VISIBLE);
            dugmeLozinka.setOnClickListener(v -> PromenaLozinkeDialog.prikazi(getChildFragmentManager()));
            PromenaLozinkeDialog.slusajPromenu(getChildFragmentManager(), getViewLifecycleOwner(), () ->
                    Snackbar.make(view, R.string.lozinka_promenjena, Snackbar.LENGTH_LONG).show());
            View dugmeOdjava = view.findViewById(R.id.dugme_odjava);
            dugmeOdjava.setVisibility(View.VISIBLE);
            // Posle odjave MainActivity vodi na prijavu, jer profil vidi samo prijavljen korisnik
            dugmeOdjava.setOnClickListener(v -> DijalogPotvrde.prikazi(requireContext(),
                    getString(R.string.profil_odjava_naslov), getString(R.string.profil_odjava_poruka),
                    R.string.profil_odjavi_se, () -> SesijaKorisnika.getInstance(requireContext()).odjavi()));
        }

        viewModel.postavi(uid);
        if (!svoj) {
            pratiDodeluUloge(view);
        }
        prikaziRecepte(view);
        stanje.ucitavanje();
        viewModel.getProfil().observe(getViewLifecycleOwner(), this::prikazi);
        View cuvanjeSlike = view.findViewById(R.id.cuvanje_slike);
        viewModel.getCuvanjeSlike().observe(getViewLifecycleOwner(), cuva ->
                cuvanjeSlike.setVisibility(cuva ? View.VISIBLE : View.GONE));
        viewModel.getIzmenaNeuspela().observe(getViewLifecycleOwner(), neuspela -> {
            if (neuspela) {
                Snackbar.make(view, R.string.profil_izmena_neuspela, Snackbar.LENGTH_LONG).show();
                viewModel.porukaPrikazana();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        if (viewModel.getProfil() != null) {
            viewModel.ucitajRecepte();
        }
    }

    private void pratiDodeluUloge(View view) {
        dugmeAdmin.setOnClickListener(v -> {
            Korisnik k = viewModel.getProfil().getValue();
            if (k == null) {
                return;
            }
            DijalogPotvrde.prikazi(requireContext(), getString(R.string.profil_dodela_naslov),
                    getString(R.string.profil_dodela_poruka, k.getKorisnickoIme()),
                    R.string.profil_dodeli, viewModel::dodeliUloguAdministratora);
        });
        viewModel.getDodelaUToku().observe(getViewLifecycleOwner(), uToku -> dugmeAdmin.setEnabled(!uToku));
        viewModel.getDodelaUspela().observe(getViewLifecycleOwner(), uspela -> {
            if (uspela == null) {
                return;
            }
            Korisnik k = viewModel.getProfil().getValue();
            String poruka = uspela && k != null
                    ? getString(R.string.profil_dodela_uspela, k.getKorisnickoIme())
                    : getString(R.string.profil_dodela_neuspela);
            Snackbar.make(view, poruka, Snackbar.LENGTH_LONG).show();
            viewModel.porukaDodelePrikazana();
        });
    }

    private void prikaziRecepte(View view) {
        RecyclerView lista = view.findViewById(R.id.recepti);
        View prazno = view.findViewById(R.id.recepti_prazno);
        int kolone = getResources().getConfiguration().screenWidthDp >= 600 ? 2 : 1;
        lista.setLayoutManager(new GridLayoutManager(requireContext(), kolone));
        KarticaReceptaAdapter adapter = new KarticaReceptaAdapter(getViewLifecycleOwner(), recept -> {
            Bundle argumenti = new Bundle();
            argumenti.putString(DetaljiReceptaFragment.ARG_RECEPT_ID, recept.getId());
            NavHostFragment.findNavController(this).navigate(R.id.detaljiReceptaFragment, argumenti);
        });
        lista.setAdapter(adapter);
        viewModel.getRecepti().observe(getViewLifecycleOwner(), recepti -> {
            adapter.postaviRecepte(recepti);
            prazno.setVisibility(recepti.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void prikazi(@Nullable Korisnik korisnik) {
        if (korisnik == null) {
            sadrzaj.setVisibility(View.GONE);
            stanje.prazno(getString(R.string.profil_nedostupan));
            return;
        }
        stanje.sakrij();
        sadrzaj.setVisibility(View.VISIBLE);

        korisnickoIme.setText(korisnik.getKorisnickoIme());
        oznakaAdmin.setVisibility(korisnik.jeAdministrator() ? View.VISIBLE : View.GONE);
        // Dugme vidi samo administrator, na tudjem profilu korisnika koji jos nije administrator
        boolean mozeDodela = !svoj && SesijaKorisnika.getInstance(requireContext()).jeAdmin()
                && !korisnik.jeAdministrator();
        dugmeAdmin.setVisibility(mozeDodela ? View.VISIBLE : View.GONE);
        // Oblik "Objavljeni recepti: N" je tacan za svaki broj; srpska mnozina zavisi od jezika telefona
        brojRecepata.setText(getString(R.string.profil_broj_recepata, korisnik.getBrojRecepata()));
        prikaziSliku(korisnik.getSlikaId());

        String tekstRegiona = PrikazLokacije.tekst(korisnik.getRegion());
        region.setText(tekstRegiona != null ? tekstRegiona : getString(R.string.profil_region_nije_unet));

        boolean imaBiografiju = korisnik.getBiografija() != null && !korisnik.getBiografija().isEmpty();
        // Na tudjem profilu prazna biografija se ne prikazuje, jer je opciona
        odeljakBiografija.setVisibility(imaBiografiju || svoj ? View.VISIBLE : View.GONE);
        biografija.setText(imaBiografiju ? korisnik.getBiografija() : getString(R.string.profil_nema_biografije));
    }

    private void prikaziSliku(@Nullable String slikaId) {
        // Profil se prati uzivo; ista slika se ne ucitava ponovo pri svakoj promeni
        if (slikaId != null && slikaId.equals(prikazanaSlikaId)) {
            return;
        }
        prikazanaSlikaId = slikaId;
        if (slikaId == null) {
            slika.setScaleType(ImageView.ScaleType.CENTER);
            slika.setImageResource(R.drawable.ic_profil_prazan);
            return;
        }
        slika.setScaleType(ImageView.ScaleType.CENTER_CROP);
        PrikazSlike.prikazi(slika, slikaId, false);
    }

    private void izmeniBiografiju() {
        View pogled = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_biografija, null);
        TextInputEditText unos = pogled.findViewById(R.id.unos_biografija);
        Korisnik k = viewModel.getProfil().getValue();
        if (k != null && k.getBiografija() != null) {
            unos.setText(k.getBiografija());
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profil_biografija)
                .setView(pogled)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.profil_sacuvaj, (d, w) ->
                        viewModel.izmeniBiografiju(unos.getText() == null ? "" : unos.getText().toString()))
                .show();
    }
}
