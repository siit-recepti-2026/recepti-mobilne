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
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.DijalogPotvrde;
import rs.ac.uns.ftn.siit.recepti.ui.zajednicko.PrikazStanja;

// Evidencija namirnica koje korisnik trenutno ima.
public class NamirniceFragment extends Fragment implements EvidencijaAdapter.Akcije {

    private static final String FORMA = "forma_evidencije";

    private EvidencijaViewModel viewModel;
    private EvidencijaAdapter adapter;
    private PrikazStanja stanje;

    public NamirniceFragment() {
        super(R.layout.fragment_namirnice);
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

        view.findViewById(R.id.dugme_dodaj).setOnClickListener(v ->
                IzborNamirniceDialog.prikazi(getChildFragmentManager()));
        IzborNamirniceDialog.slusajIzbor(getChildFragmentManager(), getViewLifecycleOwner(),
                this::dodaj);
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
        StavkaEvidencije stavka = new StavkaEvidencije();
        stavka.setNamirnicaId(namirnica.getId());
        stavka.setNaziv(namirnica.getNaziv());
        stavka.setBrend(namirnica.getBrend());
        stavka.setMernaJedinica(namirnica.getMernaJedinica());
        otvoriFormu(stavka);
    }

    @Override
    public void izmeni(StavkaEvidencije stavka) {
        otvoriFormu(stavka);
    }

    @Override
    public void obrisi(StavkaEvidencije stavka) {
        DijalogPotvrde.prikazi(requireContext(),
                getString(R.string.evidencija_obrisi_naslov),
                getString(R.string.evidencija_obrisi_poruka, stavka.getNaziv()),
                R.string.obrisi,
                () -> viewModel.obrisi(stavka));
    }

    private void otvoriFormu(StavkaEvidencije stavka) {
        if (getChildFragmentManager().findFragmentByTag(FORMA) == null) {
            StavkaEvidencijeDialog.napravi(stavka).show(getChildFragmentManager(), FORMA);
        }
    }
}