package rs.ac.uns.ftn.siit.recepti.ui.recept;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.TooltipCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.KorakPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaSifarnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.SifarnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.AlergeniRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.SkaliranjeRecepta;
import rs.ac.uns.ftn.siit.recepti.ui.lokacija.PrikazLokacije;
import rs.ac.uns.ftn.siit.recepti.ui.profil.ProfilFragment;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;
import rs.ac.uns.ftn.siit.recepti.ui.kupovina.DodavanjeNaListuDialog;

// Detalji recepta; vidi ih i gost. Otvara se sa ARG_RECEPT_ID.
public class DetaljiReceptaFragment extends Fragment {

    public static final String ARG_RECEPT_ID = "receptId";

    private static final VrstaSifarnika[] SIFARNICI = {
            VrstaSifarnika.TIP_JELA, VrstaSifarnika.TIP_OBROKA,
            VrstaSifarnika.TIP_ISHRANE, VrstaSifarnika.ALERGEN};

    private final SifarnikRepository sifarnici = SifarnikRepository.getInstance();
    private final NamirnicaRepository namirnice = NamirnicaRepository.getInstance();
    private final DecimalFormat formatKolicine =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(new Locale("sr", "RS")));

    private DetaljiReceptaViewModel viewModel;
    private PrikazStanja stanje;
    private View sadrzaj;
    private Recept prikazan;

    public DetaljiReceptaFragment() {
        super(R.layout.fragment_detalji_recepta);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(DetaljiReceptaViewModel.class);
        // Pri povratku nazad Android pravi novi prikaz, pa se sve popunjava iznova
        prikazan = null;
        stanje = view.findViewById(R.id.stanje);
        sadrzaj = view.findViewById(R.id.sadrzaj);

        String receptId = getArguments() == null ? null : getArguments().getString(ARG_RECEPT_ID);
        if (receptId == null) {
            stanje.prazno(getString(R.string.recept_nedostupan));
            return;
        }
        viewModel.postavi(receptId);
        stanje.ucitavanje();
        viewModel.getRecept().observe(getViewLifecycleOwner(), this::prikazi);

        // Nazivi tipova i alergena stizu posle recepta, pa se prikaz osvezava kad stignu
        for (VrstaSifarnika vrsta : SIFARNICI) {
            sifarnici.getAktivne(vrsta).observe(getViewLifecycleOwner(), s -> osvezi());
        }
        viewModel.getNamirnice().observe(getViewLifecycleOwner(), n -> osvezi());

        view.findViewById(R.id.manje_osoba).setOnClickListener(v -> viewModel.promeniBrojOsoba(-1));
        view.findViewById(R.id.vise_osoba).setOnClickListener(v -> viewModel.promeniBrojOsoba(1));
        viewModel.getBrojOsoba().observe(getViewLifecycleOwner(), broj -> osvezi());

        view.findViewById(R.id.dugme_na_listu).setOnClickListener(v -> dodajNaListu());
        view.findViewById(R.id.dugme_izmeni).setOnClickListener(v -> {
            Bundle argumenti = new Bundle();
            argumenti.putString(FormaReceptaFragment.ARG_RECEPT_ID, receptId);
            NavHostFragment.findNavController(this).navigate(R.id.formaReceptaFragment, argumenti);
        });
        view.findViewById(R.id.dugme_obrisi).setOnClickListener(v -> DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.recept_obrisi_naslov), getString(R.string.recept_obrisi_poruka),
                R.string.recept_obrisi, viewModel::obrisi));
        viewModel.getBrisanje().observe(getViewLifecycleOwner(), this::brisanje);
        pratiOmiljen(view);
    }

    private void pratiOmiljen(View view) {
        MaterialButton dugme = view.findViewById(R.id.dugme_omiljeni);
        dugme.setOnClickListener(v -> {
            // Omiljene ima samo prijavljen korisnik; gost ide na prijavu (sekcija 2.2)
            if (!SesijaKorisnika.getInstance(requireContext()).jePrijavljen()) {
                NavHostFragment.findNavController(this).navigate(R.id.prijavaFragment);
                return;
            }
            viewModel.promeniOmiljen();
        });
        viewModel.getOmiljen().observe(getViewLifecycleOwner(), omiljen -> {
            boolean jeste = Boolean.TRUE.equals(omiljen);
            dugme.setIconResource(jeste ? R.drawable.ic_omiljeni : R.drawable.ic_omiljeni_prazno);
            dugme.setContentDescription(getString(jeste ? R.string.omiljeni_ukloni : R.string.omiljeni_dodaj));
            TooltipCompat.setTooltipText(dugme, dugme.getContentDescription());
        });
        viewModel.getOmiljenUToku().observe(getViewLifecycleOwner(), uToku -> dugme.setEnabled(!uToku));
        viewModel.getOmiljenGreska().observe(getViewLifecycleOwner(), greska -> {
            if (greska) {
                Toast.makeText(requireContext(), R.string.omiljeni_greska, Toast.LENGTH_LONG).show();
                viewModel.greskaOmiljenogPrikazana();
            }
        });
    }

    // Liste za kupovinu ima samo prijavljen korisnik; gost ide na prijavu (sekcija 11.1)
    private void dodajNaListu() {
        if (!SesijaKorisnika.getInstance(requireContext()).jePrijavljen()) {
            NavHostFragment.findNavController(this).navigate(R.id.prijavaFragment);
            return;
        }
        Integer osoba = viewModel.getBrojOsoba().getValue();
        if (prikazan != null && osoba != null) {
            DodavanjeNaListuDialog.prikazi(getChildFragmentManager(), prikazan.getNaziv(),
                    SkaliranjeRecepta.skaliraj(prikazan.getSastojci(), prikazan.getBrojPorcija(), osoba));
        }
    }

    private void osvezi() {
        if (prikazan != null) {
            prikazi(prikazan);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        // Posle izmene recepta (#17) prikaz mora da pokaze nove podatke
        if (viewModel != null && viewModel.trebaOsveziti()) {
            viewModel.osvezi();
        }
        if (viewModel != null) {
            viewModel.proveriOmiljen();
        }
    }

    private void prikazi(@Nullable Recept recept) {
        if (recept == null) {
            sadrzaj.setVisibility(View.GONE);
            stanje.prazno(getString(R.string.recept_nedostupan));
            return;
        }
        // Ceo prikaz se osvezava kad stigne nov recept (prvi put ili posle izmene),
        // a kad stignu samo sifarnici ili namirnice, osvezavaju se delovi koji od njih zavise
        boolean prviPut = recept != prikazan;
        prikazan = recept;
        View v = requireView();
        stanje.sakrij();
        sadrzaj.setVisibility(View.VISIBLE);

        if (prviPut) {
            PrikazSlike.prikazi(v.findViewById(R.id.glavna_slika), recept.getGlavnaSlikaId(), false);
            ((TextView) v.findViewById(R.id.naziv)).setText(recept.getNaziv());
            prikaziAutora(v.findViewById(R.id.autor), recept);
            prikaziDodatneSlike(v, recept.getDodatneSlikeIds());
            prikaziVideo(v.findViewById(R.id.dugme_video), recept.getVideo());
            prikaziOpcioni(v.findViewById(R.id.naslov_prica), v.findViewById(R.id.prica), recept.getPrica());
            String mojId = SesijaKorisnika.getInstance(requireContext()).getKorisnikId();
            v.findViewById(R.id.akcije_autora).setVisibility(
                    recept.getAutorId() != null && recept.getAutorId().equals(mojId) ? View.VISIBLE : View.GONE);
        }
        ((TextView) v.findViewById(R.id.osnovno)).setText(osnovniPodaci(recept));
        viewModel.postaviOriginalnoOsoba(recept.getBrojPorcija());
        Integer osoba = viewModel.getBrojOsoba().getValue();
        int brojOsoba = osoba == null ? recept.getBrojPorcija() : osoba;
        ((TextView) v.findViewById(R.id.broj_osoba)).setText(String.valueOf(brojOsoba));
        v.findViewById(R.id.manje_osoba).setEnabled(brojOsoba > SkaliranjeRecepta.MIN_OSOBA);
        v.findViewById(R.id.vise_osoba).setEnabled(brojOsoba < SkaliranjeRecepta.MAX_OSOBA);
        TextView original = v.findViewById(R.id.original_osoba);
        original.setVisibility(brojOsoba == recept.getBrojPorcija() ? View.GONE : View.VISIBLE);
        original.setText(getString(R.string.recept_original_osoba, recept.getBrojPorcija()));
        prikaziSastojke(v.findViewById(R.id.sastojci),
                SkaliranjeRecepta.skaliraj(recept.getSastojci(), recept.getBrojPorcija(), brojOsoba));
        prikaziAlergene(v.findViewById(R.id.alergeni), recept.getSastojci());
        prikaziKorake(v.findViewById(R.id.koraci), recept.getKoraci());
    }

    private void prikaziAutora(MaterialButton dugme, Recept recept) {
        dugme.setText(getString(R.string.kartica_autor, recept.getAutorKorisnickoIme()));
        dugme.setOnClickListener(b -> {
            // Profili traze prijavu; gost ide na prijavu
            if (!SesijaKorisnika.getInstance(requireContext()).jePrijavljen()) {
                NavHostFragment.findNavController(this).navigate(R.id.prijavaFragment);
                return;
            }
            Bundle argumenti = new Bundle();
            argumenti.putString(ProfilFragment.ARG_KORISNIK_ID, recept.getAutorId());
            NavHostFragment.findNavController(this).navigate(R.id.profilKorisnikaFragment, argumenti);
        });
    }

    private String osnovniPodaci(Recept r) {
        List<String> redovi = new ArrayList<>();
        redovi.add(getString(R.string.kartica_tip_jela, naziv(VrstaSifarnika.TIP_JELA, r.getTipJelaId())));
        redovi.add(getString(R.string.kartica_tip_obroka, nazivi(VrstaSifarnika.TIP_OBROKA, r.getTipoviObrokaIds())));
        if (r.getTipoviIshraneIds() != null && !r.getTipoviIshraneIds().isEmpty()) {
            redovi.add(getString(R.string.kartica_tip_ishrane, nazivi(VrstaSifarnika.TIP_ISHRANE, r.getTipoviIshraneIds())));
        }
        redovi.add(getString(R.string.kartica_porcije_vreme, r.getBrojPorcija(), r.getUkupnoVremeMin()));
        redovi.add(r.getBrojOcena() == 0 ? getString(R.string.kartica_nema_ocena)
                : getString(R.string.kartica_ocena, r.getProsecnaOcena(), r.getBrojOcena()));
        String poreklo = PrikazLokacije.tekst(r.getPoreklo());
        if (poreklo != null) {
            redovi.add(getString(R.string.recept_poreklo, poreklo));
        }
        return String.join("\n", redovi);
    }

    private void prikaziSastojke(LinearLayout lista, List<StavkaRecepta> sastojci) {
        lista.removeAllViews();
        if (sastojci == null) {
            return;
        }
        for (StavkaRecepta stavka : sastojci) {
            TextView red = (TextView) getLayoutInflater().inflate(R.layout.item_sastojak, lista, false);
            red.setText(getString(R.string.recept_sastojak, tekstSastojka(stavka)));
            Namirnica namirnica = stavka.getNamirnicaId() == null ? null : namirnice.pronadjiPoId(stavka.getNamirnicaId());
            if (namirnica != null) {
                PrikazBrenda.oboji(red, namirnica, red.getTextColors());
            }
            lista.addView(red);
        }
    }

    // "500 g Brasno"; kolicina moze da izostane (npr. so po ukusu)
    private String tekstSastojka(StavkaRecepta stavka) {
        if (stavka.getKolicina() == null) {
            return stavka.getNaziv();
        }
        String jedinica = stavka.getMernaJedinica() == null ? "" : " " + getString(stavka.getMernaJedinica().getOznakaResId());
        return formatKolicine.format(stavka.getKolicina()) + jedinica + " " + stavka.getNaziv();
    }

    private void prikaziAlergene(TextView tekst, List<StavkaRecepta> sastojci) {
        boolean sveUcitane = namirnice.getSveNamirnice().getValue() != null;
        // Kad je spisak ucitan, namirnica koje nema u bazi nema ni alergene, pa se ne ceka na nju
        Set<String> alergeni = AlergeniRecepta.izracunaj(sastojci, id -> {
            Namirnica n = namirnice.pronadjiPoId(id);
            return n == null && sveUcitane ? new Namirnica() : n;
        });
        if (alergeni == null) {
            tekst.setText(getString(R.string.kartica_alergeni, getString(R.string.ucitavanje)));
        } else if (alergeni.isEmpty()) {
            tekst.setText(R.string.kartica_bez_alergena);
        } else {
            tekst.setText(getString(R.string.kartica_alergeni, nazivi(VrstaSifarnika.ALERGEN, new ArrayList<>(alergeni))));
        }
    }

    private void prikaziKorake(LinearLayout lista, List<KorakPripreme> koraci) {
        lista.removeAllViews();
        if (koraci == null) {
            return;
        }
        for (int i = 0; i < koraci.size(); i++) {
            KorakPripreme korak = koraci.get(i);
            View red = getLayoutInflater().inflate(R.layout.item_korak, lista, false);
            String naslov = korak.getNaslov() == null || korak.getNaslov().isEmpty()
                    ? getString(R.string.recept_korak, i + 1)
                    : getString(R.string.recept_korak_naslov, i + 1, korak.getNaslov());
            ((TextView) red.findViewById(R.id.korak_naslov)).setText(naslov);
            ((TextView) red.findViewById(R.id.korak_tip)).setText(tipKoraka(korak));
            ((TextView) red.findViewById(R.id.korak_opis)).setText(korak.getOpis());
            List<String> slike = korak.getSlikeIds();
            red.findViewById(R.id.korak_okvir_slike).setVisibility(
                    slike == null || slike.isEmpty() ? View.GONE : View.VISIBLE);
            dodajSlike(red.findViewById(R.id.korak_slike), slike);
            lista.addView(red);
        }
    }

    private String tipKoraka(KorakPripreme korak) {
        String tip = korak.getTipPripreme() == null ? "" : getString(korak.getTipPripreme().getNazivResId());
        if (korak.getTrajanjeMin() == null) {
            return tip;
        }
        return tip.isEmpty() ? getString(R.string.recept_trajanje, korak.getTrajanjeMin())
                : tip + " · " + getString(R.string.recept_trajanje, korak.getTrajanjeMin());
    }

    private void prikaziDodatneSlike(View v, List<String> slike) {
        boolean ima = slike != null && !slike.isEmpty();
        v.findViewById(R.id.naslov_slike).setVisibility(ima ? View.VISIBLE : View.GONE);
        v.findViewById(R.id.okvir_slike).setVisibility(ima ? View.VISIBLE : View.GONE);
        dodajSlike(v.findViewById(R.id.dodatne_slike), slike);
    }

    private void dodajSlike(LinearLayout red, @Nullable List<String> slike) {
        red.removeAllViews();
        if (slike == null) {
            return;
        }
        int sirina = getResources().getDimensionPixelSize(R.dimen.recept_sicica_sirina);
        int visina = getResources().getDimensionPixelSize(R.dimen.recept_sicica_visina);
        int razmak = getResources().getDimensionPixelSize(R.dimen.recept_sicica_razmak);
        for (String slikaId : slike) {
            ShapeableImageView sicica = new ShapeableImageView(requireContext());
            LinearLayout.LayoutParams parametri = new LinearLayout.LayoutParams(sirina, visina);
            parametri.setMarginEnd(razmak);
            sicica.setLayoutParams(parametri);
            sicica.setScaleType(ImageView.ScaleType.CENTER_CROP);
            sicica.setShapeAppearanceModel(ShapeAppearanceModel.builder().setAllCornerSizes(razmak).build());
            sicica.setContentDescription(getString(R.string.recept_fotografija));
            PrikazSlike.prikazi(sicica, slikaId, true);
            sicica.setOnClickListener(b -> prikaziVelikuSliku(slikaId));
            red.addView(sicica);
        }
    }

    private void prikaziVelikuSliku(String slikaId) {
        ImageView velika = new ImageView(requireContext());
        velika.setAdjustViewBounds(true);
        velika.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        PrikazSlike.prikazi(velika, slikaId, false);
        new MaterialAlertDialogBuilder(requireContext()).setView(velika)
                .setPositiveButton(R.string.recept_zatvori, null).show();
    }

    private void prikaziVideo(MaterialButton dugme, @Nullable String video) {
        if (video == null || video.isEmpty()) {
            dugme.setVisibility(View.GONE);
            return;
        }
        dugme.setVisibility(View.VISIBLE);
        dugme.setOnClickListener(b -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(video)));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(requireContext(), R.string.recept_video_greska, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void prikaziOpcioni(View naslov, TextView tekst, @Nullable String vrednost) {
        boolean ima = vrednost != null && !vrednost.trim().isEmpty();
        naslov.setVisibility(ima ? View.VISIBLE : View.GONE);
        tekst.setVisibility(ima ? View.VISIBLE : View.GONE);
        tekst.setText(vrednost);
    }

    private String naziv(VrstaSifarnika vrsta, @Nullable String id) {
        SifarnikStavka stavka = id == null ? null : sifarnici.pronadjiPoId(vrsta, id);
        return stavka == null ? getString(R.string.kartica_nedostupno) : stavka.getNaziv();
    }

    private String nazivi(VrstaSifarnika vrsta, @Nullable List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return getString(R.string.kartica_nedostupno);
        }
        List<String> nazivi = new ArrayList<>();
        for (String id : ids) {
            nazivi.add(naziv(vrsta, id));
        }
        return String.join(", ", nazivi);
    }

    private void brisanje(@Nullable DetaljiReceptaViewModel.Brisanje stanjeBrisanja) {
        if (stanjeBrisanja == null) {
            return;
        }
        requireView().findViewById(R.id.dugme_obrisi)
                .setEnabled(stanjeBrisanja != DetaljiReceptaViewModel.Brisanje.U_TOKU);
        if (stanjeBrisanja == DetaljiReceptaViewModel.Brisanje.USPELO) {
            Toast.makeText(requireContext(), R.string.recept_obrisan, Toast.LENGTH_SHORT).show();
            viewModel.porukaPrikazana();
            NavHostFragment.findNavController(this).navigateUp();
        } else if (stanjeBrisanja == DetaljiReceptaViewModel.Brisanje.NEUSPELO) {
            Toast.makeText(requireContext(), R.string.recept_brisanje_neuspelo, Toast.LENGTH_LONG).show();
            viewModel.porukaPrikazana();
        }
    }
}
