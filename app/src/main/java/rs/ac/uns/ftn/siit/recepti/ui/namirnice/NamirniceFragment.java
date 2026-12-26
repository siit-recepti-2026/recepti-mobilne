package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.SkeniranProizvod;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Evidencija namirnica koje korisnik trenutno ima.
public class NamirniceFragment extends Fragment implements EvidencijaAdapter.Akcije {

    private static final String FORMA = "forma_evidencije";

    private EvidencijaViewModel viewModel;
    private SkeniranjeViewModel skeniranje;
    private SkenerBarkoda skener;
    private EvidencijaAdapter adapter;
    private PrikazStanja stanje;

    public NamirniceFragment() {
        super(R.layout.fragment_namirnice);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        skeniranje = new ViewModelProvider(this).get(SkeniranjeViewModel.class);
        skener = new SkenerBarkoda(this,
                barkod -> skeniranje.pronadji(barkod),
                () -> UnosBarkodaDialog.prikazi(getChildFragmentManager()));
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(EvidencijaViewModel.class);
        stanje = view.findViewById(R.id.stanje_evidencije);
        adapter = new EvidencijaAdapter(this);

        RecyclerView lista = view.findViewById(R.id.lista_evidencija);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        lista.setAdapter(adapter);

        stanje.ucitavanje();
        viewModel.getEvidencija().observe(getViewLifecycleOwner(), this::prikazi);
        // Boja brendirane namirnice se zna tek kad se ucita spisak namirnica
        viewModel.getNamirnice().observe(getViewLifecycleOwner(),
                namirnice -> adapter.notifyDataSetChanged());

        view.findViewById(R.id.dugme_dodaj).setOnClickListener(v -> {
            // Ako je izbor posle skeniranja otkazan, taj proizvod se vise ne ceka
            skeniranje.sacekajIzbor(null);
            IzborNamirniceDialog.prikazi(getChildFragmentManager());
        });
        IzborNamirniceDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(),
                this::dodaj);
        pripremiSkeniranje(view);
    }

    private void pripremiSkeniranje(View view) {
        View dugmeSkeniraj = view.findViewById(R.id.dugme_skeniraj);
        View napredak = view.findViewById(R.id.napredak_skeniranja);
        dugmeSkeniraj.setOnClickListener(v -> skener.pokreni());
        UnosBarkodaDialog.slusajUnos(getChildFragmentManager(), getViewLifecycleOwner(),
                barkod -> skeniranje.pronadji(barkod));

        skeniranje.getTraziSe().observe(getViewLifecycleOwner(), traziSe -> {
            napredak.setVisibility(traziSe ? View.VISIBLE : View.GONE);
            dugmeSkeniraj.setEnabled(!traziSe);
        });
        skeniranje.getRezultat().observe(getViewLifecycleOwner(), this::obradiSkenirano);
    }

    private void obradiSkenirano(@Nullable SkeniranProizvod proizvod) {
        if (proizvod == null) {
            return;
        }
        skeniranje.rezultatObradjen();

        StavkaEvidencije postojeca = viewModel.pronadjiPoBarkodu(proizvod.getBarkod());
        Namirnica poznata = viewModel.pronadjiNamirnicuPoBarkodu(proizvod.getBarkod());
        if (postojeca != null) {
            StavkaEvidencije dopuna = new StavkaEvidencije();
            dopuna.setNamirnicaId(postojeca.getNamirnicaId());
            dopuna.setNaziv(postojeca.getNaziv());
            dopuna.setBrend(postojeca.getBrend());
            dopuna.setMernaJedinica(postojeca.getMernaJedinica());
            otvoriSkenirano(dopuna, proizvod);
        } else if (poznata != null) {
            otvoriSkenirano(novaStavka(poznata), proizvod);
        } else {
            skeniranje.sacekajIzbor(proizvod);
            IzborNamirniceDialog.prikazi(getChildFragmentManager(), poruka(proizvod));
        }
    }

    private String poruka(SkeniranProizvod proizvod) {
        switch (proizvod.getIshod()) {
            case PRONADJEN:
                String naziv = proizvod.getNaziv() == null
                        ? proizvod.getBarkod() : proizvod.getNaziv();
                return getString(R.string.skeniranje_pronadjen, proizvod.getBrend() == null
                        ? naziv
                        : getString(R.string.izbor_namirnice_naziv_i_brend, naziv, proizvod.getBrend()));
            case NIJE_PRONADJEN:
                return getString(R.string.skeniranje_nije_pronadjen, proizvod.getBarkod());
            default:
                return getString(R.string.skeniranje_greska);
        }
    }

    // Dopunjava stavku onim sto je procitano sa pakovanja i otvara formu.
    private void otvoriSkenirano(StavkaEvidencije stavka, SkeniranProizvod proizvod) {
        stavka.setBarkod(proizvod.getBarkod());
        if (proizvod.getBrend() != null) {
            stavka.setBrend(proizvod.getBrend());
        }
        if (proizvod.getKolicina() != null) {
            stavka.setKolicina(proizvod.getKolicina());
            stavka.setMernaJedinica(proizvod.getMernaJedinica());
        }
        otvoriFormu(StavkaEvidencijeDialog.napraviSkenirano(stavka));
    }

    private void prikazi(List<StavkaEvidencije> stavke) {
        adapter.postaviStavke(stavke);
        if (stavke.isEmpty()) {
            stanje.prazno(getString(R.string.evidencija_prazna));
        } else {
            stanje.sakrij();
        }
    }

    private void dodaj(Namirnica namirnica) {
        SkeniranProizvod proizvod = skeniranje.preuzmiNaCekanju();
        if (proizvod != null) {
            otvoriSkenirano(novaStavka(namirnica), proizvod);
        } else {
            otvoriFormu(StavkaEvidencijeDialog.napravi(novaStavka(namirnica)));
        }
    }

    private StavkaEvidencije novaStavka(Namirnica namirnica) {
        StavkaEvidencije stavka = new StavkaEvidencije();
        stavka.setNamirnicaId(namirnica.getId());
        stavka.setNaziv(namirnica.getNaziv());
        stavka.setBrend(namirnica.getBrend());
        stavka.setMernaJedinica(namirnica.getMernaJedinica());
        return stavka;
    }

    @Override
    public void izmeni(StavkaEvidencije stavka) {
        otvoriFormu(StavkaEvidencijeDialog.napravi(stavka));
    }

    @Override
    public void obrisi(StavkaEvidencije stavka) {
        DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.evidencija_obrisi_naslov),
                getString(R.string.evidencija_obrisi_poruka, stavka.getNaziv()),
                R.string.obrisi,
                () -> viewModel.obrisi(stavka));
    }

    private void otvoriFormu(StavkaEvidencijeDialog forma) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            forma.show(getChildFragmentManager(), FORMA);
        }
    }
}