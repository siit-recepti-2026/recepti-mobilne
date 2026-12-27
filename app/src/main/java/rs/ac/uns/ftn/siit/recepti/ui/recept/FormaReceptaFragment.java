package rs.ac.uns.ftn.siit.recepti.ui.recept;

import android.graphics.Rect;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaSifarnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SesijaKorisnika;
import rs.ac.uns.ftn.siit.recepti.data.repository.SifarnikRepository;
import rs.ac.uns.ftn.siit.recepti.domain.AlergeniRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.GreskaRecepta;
import rs.ac.uns.ftn.siit.recepti.ui.lokacija.IzborLokacijeDialog;
import rs.ac.uns.ftn.siit.recepti.ui.lokacija.PrikazLokacije;
import rs.ac.uns.ftn.siit.recepti.ui.namirnice.IzborNamirniceDialog;
import rs.ac.uns.ftn.siit.recepti.ui.recept.FormaReceptaViewModel.CiljSlike;
import rs.ac.uns.ftn.siit.recepti.ui.recept.FormaReceptaViewModel.UnosKoraka;
import rs.ac.uns.ftn.siit.recepti.ui.recept.FormaReceptaViewModel.UnosSastojka;
import rs.ac.uns.ftn.siit.recepti.ui.slike.IzborSlike;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazBrenda;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Forma za novi recept i za izmenu postojeceg (sekcije 3 i 3.1). Za izmenu se prosledi ARG_RECEPT_ID.
public class FormaReceptaFragment extends Fragment {

    public static final String ARG_RECEPT_ID = "receptId";

    private final SifarnikRepository sifarnici = SifarnikRepository.getInstance();
    private FormaReceptaViewModel vm;
    private final IzborSlike izborSlike = new IzborSlike(this, uri -> vm.otpremiSliku(requireContext(), uri));

    private NestedScrollView skrol;
    private TextInputLayout poljeNaziv, poljeTipJela, poljePorcije, poljeVreme, poljeVideo, poljePrica;
    private MaterialAutoCompleteTextView tipJela;
    private ChipGroup tipoviObroka, tipoviIshrane;
    private TextView greskaObroci, greskaIshrana, greskaGlavnaSlika, greskaSastojci, greskaKoraci;
    private ShapeableImageView glavnaSlika;
    private View dugmeUkloniGlavnu, dugmeDodatnaSlika, dugmeObjavi, napredak;
    private LinearLayout dodatneSlike, sastojci, koraci;
    private TextView poreklo, alergeni;
    private List<SifarnikStavka> tipoviJela = new ArrayList<>();
    private String prikazanaGlavna;
    private boolean povezano;

    public FormaReceptaFragment() {
        super(R.layout.fragment_forma_recepta);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        vm = new ViewModelProvider(this).get(FormaReceptaViewModel.class);
        if (!SesijaKorisnika.getInstance(requireContext()).jePrijavljen()) {
            NavHostFragment.findNavController(this).navigateUp();
            return;
        }
        prikazanaGlavna = null;
        povezano = false;
        nadjiPoglede(view);
        PrikazStanja stanje = view.findViewById(R.id.stanje);

        String receptId = getArguments() == null ? null : getArguments().getString(ARG_RECEPT_ID);
        if (receptId != null) {
            vm.ucitaj(receptId);
            ((MaterialButton) dugmeObjavi).setText(R.string.forma_sacuvaj_izmene);
            // Naslov u gornjoj traci dolazi iz navigacije ("Novi recept"), pa se za izmenu menja ovde
            MaterialToolbar traka = requireActivity().findViewById(R.id.toolbar);
            if (traka != null) {
                traka.setTitle(R.string.forma_izmena_naslov);
            }
        }
        vm.getUcitavanje().observe(getViewLifecycleOwner(), u -> {
            if (u == FormaReceptaViewModel.Ucitavanje.UCITAVA) {
                skrol.setVisibility(View.GONE);
                stanje.ucitavanje();
            } else if (u == FormaReceptaViewModel.Ucitavanje.NEDOSTUPAN) {
                skrol.setVisibility(View.GONE);
                stanje.prazno(getString(R.string.recept_nedostupan));
            } else {
                stanje.sakrij();
                skrol.setVisibility(View.VISIBLE);
                if (!povezano) {
                    povezano = true;
                    poveziFormu(view);
                }
            }
        });

        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (!vm.imaSadrzaja()) {
                            setEnabled(false);
                            NavHostFragment.findNavController(FormaReceptaFragment.this).navigateUp();
                            return;
                        }
                        boolean izmena = vm.jeIzmena();
                        new MaterialAlertDialogBuilder(requireContext())
                                .setTitle(izmena ? R.string.forma_odbaci_izmene_naslov : R.string.forma_odbaci_naslov)
                                .setMessage(izmena ? R.string.forma_odbaci_izmene_poruka : R.string.forma_odbaci_poruka)
                                .setNegativeButton(R.string.otkazi, null)
                                .setPositiveButton(R.string.forma_odbaci, (d, w) -> {
                                    setEnabled(false);
                                    NavHostFragment.findNavController(FormaReceptaFragment.this).navigateUp();
                                })
                                .show();
                    }
                });
    }

    // Polja se povezuju tek kad su podaci tu (kod izmene posle ucitavanja recepta)
    private void poveziFormu(View view) {
        povezi(view.findViewById(R.id.naziv), poljeNaziv, vm.getNaziv(), vm::setNaziv);
        povezi(view.findViewById(R.id.porcije), poljePorcije, vm.getPorcije(), vm::setPorcije);
        povezi(view.findViewById(R.id.vreme), poljeVreme, vm.getVreme(), vm::setVreme);
        povezi(view.findViewById(R.id.video), poljeVideo, vm.getVideo(), vm::setVideo);
        povezi(view.findViewById(R.id.prica), poljePrica, vm.getPrica(), vm::setPrica);

        sifarnici.getAktivne(VrstaSifarnika.TIP_JELA).observe(getViewLifecycleOwner(), this::prikaziTipoveJela);
        tipJela.setOnItemClickListener((roditelj, v, pozicija, id) -> {
            vm.setTipJelaId(tipoviJela.get(pozicija).getId());
            poljeTipJela.setError(null);
        });
        sifarnici.getAktivne(VrstaSifarnika.TIP_OBROKA).observe(getViewLifecycleOwner(),
                s -> prikaziCipove(tipoviObroka, s, vm.getTipoviObroka(), greskaObroci));
        sifarnici.getAktivne(VrstaSifarnika.TIP_ISHRANE).observe(getViewLifecycleOwner(),
                s -> prikaziCipove(tipoviIshrane, s, vm.getTipoviIshrane(), greskaIshrana));
        sifarnici.getAktivne(VrstaSifarnika.ALERGEN).observe(getViewLifecycleOwner(), s -> prikaziAlergene());
        NamirnicaRepository.getInstance().getSveNamirnice().observe(getViewLifecycleOwner(), n -> prikaziAlergene());

        View.OnClickListener izaberiGlavnu = v -> izaberiSliku(CiljSlike.GLAVNA, -1);
        glavnaSlika.setOnClickListener(izaberiGlavnu);
        view.findViewById(R.id.dugme_glavna_slika).setOnClickListener(izaberiGlavnu);
        dugmeUkloniGlavnu.setOnClickListener(v -> vm.ukloniGlavnuSliku());
        dugmeDodatnaSlika.setOnClickListener(v -> izaberiSliku(CiljSlike.DODATNA, -1));
        vm.getPromenaSlika().observe(getViewLifecycleOwner(), p -> prikaziSlike());

        prikaziPoreklo();
        view.findViewById(R.id.dugme_poreklo).setOnClickListener(v ->
                IzborLokacijeDialog.prikazi(getChildFragmentManager(), vm.getPoreklo() != null));
        IzborLokacijeDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(), lokacija -> {
            vm.setPoreklo(lokacija);
            prikaziPoreklo();
        });

        view.findViewById(R.id.dugme_dodaj_sastojak).setOnClickListener(v ->
                IzborNamirniceDialog.prikazi(getChildFragmentManager()));
        IzborNamirniceDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(), namirnica -> {
            if (!vm.dodajSastojak(namirnica)) {
                Toast.makeText(requireContext(), R.string.forma_sastojak_postoji, Toast.LENGTH_SHORT).show();
            }
            greskaSastojci.setVisibility(View.GONE);
        });
        vm.getPromenaSastojaka().observe(getViewLifecycleOwner(), p -> prikaziSastojke());

        view.findViewById(R.id.dugme_dodaj_korak).setOnClickListener(v -> vm.dodajKorak());
        vm.getPromenaKoraka().observe(getViewLifecycleOwner(), p -> prikaziKorake());

        dugmeObjavi.setOnClickListener(v -> {
            if (!vm.jeIzmena()) {
                vm.sacuvaj();
                return;
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.forma_sacuvaj_naslov)
                    .setMessage(R.string.forma_sacuvaj_poruka)
                    .setNegativeButton(R.string.otkazi, null)
                    .setPositiveButton(R.string.forma_sacuvaj_izmene, (d, w) -> vm.sacuvaj())
                    .show();
        });
        vm.getOtpremanje().observe(getViewLifecycleOwner(), broj -> osveziDugme());
        vm.getCuvanje().observe(getViewLifecycleOwner(), cuva -> osveziDugme());
        vm.getGreske().observe(getViewLifecycleOwner(), this::prikaziGreske);
        vm.getIshod().observe(getViewLifecycleOwner(), this::obradiIshod);
    }

    private void nadjiPoglede(View v) {
        skrol = v.findViewById(R.id.skrol);
        poljeNaziv = v.findViewById(R.id.polje_naziv);
        poljeTipJela = v.findViewById(R.id.polje_tip_jela);
        poljePorcije = v.findViewById(R.id.polje_porcije);
        poljeVreme = v.findViewById(R.id.polje_vreme);
        poljeVideo = v.findViewById(R.id.polje_video);
        poljePrica = v.findViewById(R.id.polje_prica);
        tipJela = v.findViewById(R.id.tip_jela);
        tipoviObroka = v.findViewById(R.id.tipovi_obroka);
        tipoviIshrane = v.findViewById(R.id.tipovi_ishrane);
        greskaObroci = v.findViewById(R.id.greska_obroci);
        greskaIshrana = v.findViewById(R.id.greska_ishrana);
        greskaGlavnaSlika = v.findViewById(R.id.greska_glavna_slika);
        greskaSastojci = v.findViewById(R.id.greska_sastojci);
        greskaKoraci = v.findViewById(R.id.greska_koraci);
        glavnaSlika = v.findViewById(R.id.glavna_slika);
        dugmeUkloniGlavnu = v.findViewById(R.id.dugme_ukloni_glavnu);
        dugmeDodatnaSlika = v.findViewById(R.id.dugme_dodatna_slika);
        dugmeObjavi = v.findViewById(R.id.dugme_objavi);
        napredak = v.findViewById(R.id.napredak);
        dodatneSlike = v.findViewById(R.id.dodatne_slike);
        sastojci = v.findViewById(R.id.sastojci);
        koraci = v.findViewById(R.id.koraci);
        poreklo = v.findViewById(R.id.poreklo);
        alergeni = v.findViewById(R.id.alergeni);
    }

    // Osnovno

    private void prikaziTipoveJela(List<SifarnikStavka> stavke) {
        tipoviJela = stavke == null ? new ArrayList<>() : stavke;
        List<String> nazivi = new ArrayList<>();
        String izabran = null;
        for (SifarnikStavka s : tipoviJela) {
            nazivi.add(s.getNaziv());
            if (s.getId().equals(vm.getTipJelaId())) {
                izabran = s.getNaziv();
            }
        }
        tipJela.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, nazivi));
        if (izabran != null) {
            tipJela.setText(izabran, false);
        }
    }

    private void prikaziCipove(ChipGroup grupa, List<SifarnikStavka> stavke, Set<String> izabrani, TextView greska) {
        grupa.removeAllViews();
        if (stavke == null) {
            return;
        }
        for (SifarnikStavka s : stavke) {
            Chip cip = (Chip) getLayoutInflater().inflate(R.layout.item_chip_filter, grupa, false);
            cip.setText(s.getNaziv());
            cip.setChecked(izabrani.contains(s.getId()));
            cip.setOnCheckedChangeListener((c, oznacen) -> {
                if (oznacen) {
                    izabrani.add(s.getId());
                } else {
                    izabrani.remove(s.getId());
                }
                vm.oznaciIzmenu();
                greska.setVisibility(View.GONE);
            });
            grupa.addView(cip);
        }
    }

    // Slike

    private void izaberiSliku(CiljSlike cilj, int korak) {
        vm.postaviCilj(cilj, korak);
        izborSlike.prikazi();
    }

    private void prikaziSlike() {
        String glavna = vm.getGlavnaSlika();
        if (glavna == null || !glavna.equals(prikazanaGlavna)) {
            PrikazSlike.prikazi(glavnaSlika, glavna, false);
            prikazanaGlavna = glavna;
        }
        dugmeUkloniGlavnu.setVisibility(glavna == null ? View.GONE : View.VISIBLE);
        if (glavna != null) {
            greskaGlavnaSlika.setVisibility(View.GONE);
        }
        dodatneSlike.removeAllViews();
        for (String slikaId : vm.getDodatneSlike()) {
            dodatneSlike.addView(sicica(dodatneSlike, slikaId, () -> vm.ukloniDodatnuSliku(slikaId)));
        }
        dugmeDodatnaSlika.setEnabled(vm.mozeJosDodatnih());
    }

    private View sicica(LinearLayout roditelj, String slikaId, Runnable ukloni) {
        View v = getLayoutInflater().inflate(R.layout.item_slika_forma, roditelj, false);
        PrikazSlike.prikazi(v.findViewById(R.id.slika), slikaId, true);
        v.findViewById(R.id.ukloni).setOnClickListener(b -> ukloni.run());
        return v;
    }

    // Dodatno

    private void prikaziPoreklo() {
        String tekst = PrikazLokacije.tekst(vm.getPoreklo());
        poreklo.setText(tekst != null ? getString(R.string.recept_poreklo, tekst) : getString(R.string.forma_poreklo_nije_uneto));
    }

    // Sastojci

    private void prikaziSastojke() {
        sastojci.removeAllViews();
        String[] jedinice = oznakeJedinica();
        List<UnosSastojka> lista = vm.getSastojci();
        for (int i = 0; i < lista.size(); i++) {
            UnosSastojka unos = lista.get(i);
            int indeks = i;
            View red = getLayoutInflater().inflate(R.layout.item_sastojak_forma, sastojci, false);
            // Redovi imaju iste id-jeve, pa Android ne sme sam da im cuva stanje; stanje je u ViewModel-u
            red.setSaveFromParentEnabled(false);
            TextView naziv = red.findViewById(R.id.naziv);
            naziv.setText(unos.namirnica.getNaziv());
            PrikazBrenda.oboji(naziv, unos.namirnica, naziv.getTextColors());

            TextInputLayout poljeKolicina = red.findViewById(R.id.polje_kolicina);
            if (unos.namirnica.isDozvoljenaBezKolicine()) {
                poljeKolicina.setPlaceholderText(getString(R.string.forma_po_ukusu));
            }
            povezi(red.findViewById(R.id.kolicina), poljeKolicina, unos.kolicina, t -> {
                unos.kolicina = t;
                vm.oznaciIzmenu();
            });

            TextInputLayout poljeJedinica = red.findViewById(R.id.polje_jedinica);
            MaterialAutoCompleteTextView jedinica = red.findViewById(R.id.jedinica);
            jedinica.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, jedinice));
            if (unos.jedinica != null) {
                jedinica.setText(getString(unos.jedinica.getOznakaResId()), false);
            }
            jedinica.setOnItemClickListener((r, v, pozicija, id) -> {
                unos.jedinica = MernaJedinica.values()[pozicija];
                vm.oznaciIzmenu();
                poljeJedinica.setError(null);
            });
            red.findViewById(R.id.ukloni).setOnClickListener(v -> vm.ukloniSastojak(indeks));
            sastojci.addView(red);
        }
        prikaziAlergene();
    }

    private String[] oznakeJedinica() {
        MernaJedinica[] sve = MernaJedinica.values();
        String[] oznake = new String[sve.length];
        for (int i = 0; i < sve.length; i++) {
            oznake[i] = getString(sve[i].getOznakaResId());
        }
        return oznake;
    }

    private void prikaziAlergene() {
        if (alergeni == null || vm.getSastojci().isEmpty()) {
            if (alergeni != null) {
                alergeni.setVisibility(View.GONE);
            }
            return;
        }
        List<StavkaRecepta> stavke = new ArrayList<>();
        Map<String, Namirnica> izForme = new HashMap<>();
        for (UnosSastojka u : vm.getSastojci()) {
            StavkaRecepta s = new StavkaRecepta();
            s.setNamirnicaId(u.namirnica.getId());
            stavke.add(s);
            izForme.put(u.namirnica.getId(), u.namirnica);
        }
        // Forma vec ima namirnice sastojaka, i kad namirnice vise nema u bazi
        Set<String> ids = AlergeniRecepta.izracunaj(stavke, izForme::get);
        alergeni.setVisibility(View.VISIBLE);
        if (ids == null) {
            alergeni.setText(getString(R.string.kartica_alergeni, getString(R.string.ucitavanje)));
        } else if (ids.isEmpty()) {
            alergeni.setText(R.string.kartica_bez_alergena);
        } else {
            List<String> nazivi = new ArrayList<>();
            for (String id : ids) {
                SifarnikStavka s = sifarnici.pronadjiPoId(VrstaSifarnika.ALERGEN, id);
                nazivi.add(s == null ? getString(R.string.kartica_nedostupno) : s.getNaziv());
            }
            alergeni.setText(getString(R.string.kartica_alergeni, String.join(", ", nazivi)));
        }
    }

    // Koraci

    private void prikaziKorake() {
        koraci.removeAllViews();
        String[] tipovi = naziviTipova();
        List<UnosKoraka> lista = vm.getKoraci();
        for (int i = 0; i < lista.size(); i++) {
            UnosKoraka unos = lista.get(i);
            int indeks = i;
            View red = getLayoutInflater().inflate(R.layout.item_korak_forma, koraci, false);
            red.setSaveFromParentEnabled(false);
            ((TextView) red.findViewById(R.id.redni_broj)).setText(getString(R.string.recept_korak, i + 1));

            View gore = red.findViewById(R.id.gore);
            View dole = red.findViewById(R.id.dole);
            View ukloni = red.findViewById(R.id.ukloni);
            gore.setEnabled(i > 0);
            dole.setEnabled(i < lista.size() - 1);
            ukloni.setEnabled(lista.size() > 1);
            gore.setOnClickListener(v -> vm.pomeriKorak(indeks, -1));
            dole.setOnClickListener(v -> vm.pomeriKorak(indeks, 1));
            ukloni.setOnClickListener(v -> vm.ukloniKorak(indeks));

            povezi(red.findViewById(R.id.naslov), red.findViewById(R.id.polje_naslov), unos.naslov, t -> {
                unos.naslov = t;
                vm.oznaciIzmenu();
            });
            povezi(red.findViewById(R.id.opis), red.findViewById(R.id.polje_opis), unos.opis, t -> {
                unos.opis = t;
                vm.oznaciIzmenu();
            });
            TextInputLayout poljeTrajanje = red.findViewById(R.id.polje_trajanje);
            povezi(red.findViewById(R.id.trajanje), poljeTrajanje, unos.trajanje, t -> {
                unos.trajanje = t;
                vm.oznaciIzmenu();
            });
            oznaciTrajanje(poljeTrajanje, unos.tip);

            TextInputLayout poljeTip = red.findViewById(R.id.polje_tip);
            MaterialAutoCompleteTextView tip = red.findViewById(R.id.tip);
            tip.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_list_item_1, tipovi));
            if (unos.tip != null) {
                tip.setText(getString(unos.tip.getNazivResId()), false);
            }
            tip.setOnItemClickListener((r, v, pozicija, id) -> {
                unos.tip = TipPripreme.values()[pozicija];
                vm.oznaciIzmenu();
                poljeTip.setError(null);
                oznaciTrajanje(poljeTrajanje, unos.tip);
            });

            LinearLayout slike = red.findViewById(R.id.slike);
            for (String slikaId : unos.slike) {
                slike.addView(sicica(slike, slikaId, () -> vm.ukloniSlikuKoraka(indeks, slikaId)));
            }
            View dodajSliku = red.findViewById(R.id.dodaj_sliku);
            dodajSliku.setEnabled(vm.mozeJosSlikaKoraka(i));
            dodajSliku.setOnClickListener(v -> izaberiSliku(CiljSlike.KORAK, indeks));
            koraci.addView(red);
        }
    }

    // Uz trajanje pise da li je obavezno, jer zavisi od tipa pripreme
    private void oznaciTrajanje(TextInputLayout polje, @Nullable TipPripreme tip) {
        polje.setHelperText(tip != null && !tip.isTrajanjeObavezno() ? getString(R.string.forma_opciono) : null);
    }

    private String[] naziviTipova() {
        TipPripreme[] svi = TipPripreme.values();
        String[] nazivi = new String[svi.length];
        for (int i = 0; i < svi.length; i++) {
            nazivi[i] = getString(svi[i].getNazivResId());
        }
        return nazivi;
    }

    // Objava i greske

    private void osveziDugme() {
        boolean otprema = vm.getOtpremanje().getValue() != null && vm.getOtpremanje().getValue() > 0;
        boolean cuva = Boolean.TRUE.equals(vm.getCuvanje().getValue());
        napredak.setVisibility(otprema || cuva ? View.VISIBLE : View.GONE);
        dugmeObjavi.setEnabled(!otprema && !cuva);
    }

    private void prikaziGreske(List<GreskaRecepta> greske) {
        for (TextInputLayout p : new TextInputLayout[]{poljeNaziv, poljeTipJela, poljePorcije, poljeVreme, poljeVideo, poljePrica}) {
            p.setError(null);
        }
        for (TextView t : new TextView[]{greskaObroci, greskaIshrana, greskaGlavnaSlika, greskaSastojci, greskaKoraci}) {
            t.setVisibility(View.GONE);
        }
        View prvo = null;
        for (GreskaRecepta g : greske) {
            View mesto = prikaziGresku(g);
            if (prvo == null) {
                prvo = mesto;
            }
        }
        if (prvo != null) {
            Rect okvir = new Rect();
            prvo.getDrawingRect(okvir);
            skrol.offsetDescendantRectToMyCoords(prvo, okvir);
            skrol.smoothScrollTo(0, Math.max(0, okvir.top - 48));
        }
    }

    @Nullable
    private View prikaziGresku(GreskaRecepta g) {
        int i = g.getIndeks();
        switch (g.getVrsta()) {
            case NAZIV_OBAVEZAN: return greska(poljeNaziv, R.string.forma_greska_obavezno);
            case NAZIV_PREDUGACAK: return greska(poljeNaziv, R.string.forma_greska_predugacko);
            case TIP_JELA_OBAVEZAN: return greska(poljeTipJela, R.string.forma_greska_izaberi);
            case TIP_OBROKA_OBAVEZAN: return greska(greskaObroci, R.string.forma_greska_bar_jedan);
            case TIP_ISHRANE_OBAVEZAN: return greska(greskaIshrana, R.string.forma_greska_bar_jedan);
            case BROJ_PORCIJA_NEISPRAVAN: return greska(poljePorcije, R.string.forma_greska_porcije);
            case VREME_PRIPREME_NEISPRAVNO: return greska(poljeVreme, R.string.forma_greska_vreme);
            case GLAVNA_SLIKA_OBAVEZNA: return greska(greskaGlavnaSlika, R.string.forma_greska_glavna_slika);
            case VIDEO_PREDUGACAK:
            case VIDEO_NEISPRAVAN: return greska(poljeVideo, R.string.forma_greska_video);
            case PRICA_PREDUGACKA: return greska(poljePrica, R.string.forma_greska_predugacko);
            case SASTOJAK_OBAVEZAN: return greska(greskaSastojci, R.string.forma_greska_sastojak);
            case PREVISE_SASTOJAKA: return greska(greskaSastojci, R.string.forma_greska_previse_sastojaka);
            case KOLICINA_OBAVEZNA: return greskaReda(sastojci, i, R.id.polje_kolicina, R.string.forma_greska_kolicina_obavezna);
            case KOLICINA_NEISPRAVNA: return greskaReda(sastojci, i, R.id.polje_kolicina, R.string.forma_greska_kolicina);
            case MERNA_JEDINICA_OBAVEZNA: return greskaReda(sastojci, i, R.id.polje_jedinica, R.string.forma_greska_izaberi);
            case KORAK_OBAVEZAN: return greska(greskaKoraci, R.string.forma_greska_korak);
            case PREVISE_KORAKA: return greska(greskaKoraci, R.string.forma_greska_previse_koraka);
            case NASLOV_KORAKA_PREDUGACAK: return greskaReda(koraci, i, R.id.polje_naslov, R.string.forma_greska_predugacko);
            case OPIS_KORAKA_OBAVEZAN: return greskaReda(koraci, i, R.id.polje_opis, R.string.forma_greska_obavezno);
            case OPIS_KORAKA_PREDUGACAK: return greskaReda(koraci, i, R.id.polje_opis, R.string.forma_greska_predugacko);
            case TIP_PRIPREME_OBAVEZAN: return greskaReda(koraci, i, R.id.polje_tip, R.string.forma_greska_izaberi);
            case TRAJANJE_OBAVEZNO: return greskaReda(koraci, i, R.id.polje_trajanje, R.string.forma_greska_trajanje_obavezno);
            case TRAJANJE_NEISPRAVNO: return greskaReda(koraci, i, R.id.polje_trajanje, R.string.forma_greska_vreme);
            default: return null;
        }
    }

    private View greska(TextInputLayout polje, @StringRes int poruka) {
        polje.setError(getString(poruka));
        return polje;
    }

    private View greska(TextView tekst, @StringRes int poruka) {
        tekst.setText(poruka);
        tekst.setVisibility(View.VISIBLE);
        return tekst;
    }

    @Nullable
    private View greskaReda(LinearLayout lista, int indeks, int poljeId, @StringRes int poruka) {
        if (indeks < 0 || indeks >= lista.getChildCount()) {
            return null;
        }
        TextInputLayout polje = lista.getChildAt(indeks).findViewById(poljeId);
        polje.setError(getString(poruka));
        return polje;
    }

    private void obradiIshod(@Nullable FormaReceptaViewModel.Ishod ishod) {
        if (ishod == null) {
            return;
        }
        vm.ishodObradjen();
        switch (ishod) {
            case OBJAVLJEN:
                Toast.makeText(requireContext(), R.string.forma_objavljen, Toast.LENGTH_SHORT).show();
                Bundle argumenti = new Bundle();
                argumenti.putString(DetaljiReceptaFragment.ARG_RECEPT_ID, vm.getObjavljenId());
                NavHostFragment.findNavController(this).navigate(R.id.detaljiReceptaFragment, argumenti,
                        new NavOptions.Builder().setPopUpTo(R.id.formaReceptaFragment, true).build());
                break;
            case IZMENJEN:
                Toast.makeText(requireContext(), R.string.forma_izmenjen, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                break;
            case GRESKA_PROVERE:
                Snackbar.make(requireView(), R.string.forma_proveri_polja, Snackbar.LENGTH_LONG).show();
                break;
            case GRESKA_CUVANJA:
                Snackbar.make(requireView(), R.string.forma_nije_sacuvan, Snackbar.LENGTH_LONG).show();
                break;
            case GRESKA_SLIKE:
                Snackbar.make(requireView(), R.string.forma_slika_nije_sacuvana, Snackbar.LENGTH_LONG).show();
                break;
        }
    }

    // Tekst iz polja ide u ViewModel pri svakoj promeni, a greska polja se brise cim korisnik krene da kuca
    private static void povezi(TextInputEditText unos, @Nullable TextInputLayout polje, String vrednost, Consumer<String> upisi) {
        unos.setText(vrednost);
        unos.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                upisi.accept(s.toString());
                if (polje != null) {
                    polje.setError(null);
                }
            }
        });
    }
}
