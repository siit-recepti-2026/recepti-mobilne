package rs.ac.uns.ftn.siit.recepti.ui.nalog;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.util.Tastatura;
import rs.ac.uns.ftn.siit.recepti.data.model.Korisnik;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;

// Ekran ne zna za navigaciju: ishod javlja kroz Fragment Result API,
// a aktivnost ili navigacija (Z1) odlucuje kuda dalje i cuva sesiju (Z7).
public class PrijavaFragment extends Fragment {

    public static final String REZULTAT = "prijava";
    public static final String AKCIJA = "akcija";
    public static final String AKCIJA_PRIJAVLJEN = "prijavljen";
    public static final String AKCIJA_REGISTRACIJA = "registracija";
    public static final String UID = "uid";
    public static final String KORISNICKO_IME = "korisnickoIme";
    public static final String ULOGA = "uloga";

    private PrijavaViewModel viewModel;

    private TextInputLayout poljeIdentifikator;
    private TextInputLayout poljeLozinka;
    private TextInputEditText unosIdentifikator;
    private TextInputEditText unosLozinka;
    private TextView greska;
    private TextView greskaAktivacija;
    private TextView aktivacijaPoruka;
    private MaterialButton dugmePrijavi;
    private MaterialButton dugmePosaljiPonovo;
    private View ucitavanje;
    private View unos;
    private View nepotvrdjen;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_prijava, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(PrijavaViewModel.class);

        poljeIdentifikator = view.findViewById(R.id.polje_identifikator);
        poljeLozinka = view.findViewById(R.id.polje_lozinka);
        unosIdentifikator = view.findViewById(R.id.unos_identifikator);
        unosLozinka = view.findViewById(R.id.unos_lozinka);
        greska = view.findViewById(R.id.greska);
        greskaAktivacija = view.findViewById(R.id.greska_aktivacija);
        aktivacijaPoruka = view.findViewById(R.id.aktivacija_poruka);
        dugmePrijavi = view.findViewById(R.id.dugme_prijavi);
        dugmePosaljiPonovo = view.findViewById(R.id.dugme_posalji_ponovo);
        ucitavanje = view.findViewById(R.id.ucitavanje);
        unos = view.findViewById(R.id.unos);
        nepotvrdjen = view.findViewById(R.id.nepotvrdjen);

        brisiGreskuPriKucanju(unosIdentifikator, poljeIdentifikator);
        brisiGreskuPriKucanju(unosLozinka, poljeLozinka);

        dugmePrijavi.setOnClickListener(v -> prijavi());
        unosLozinka.setOnEditorActionListener((v, akcija, dogadjaj) -> {
            if (akcija == EditorInfo.IME_ACTION_DONE || Tastatura.jeEnter(dogadjaj)) {
                prijavi();
                return true;
            }
            return false;
        });
        view.findViewById(R.id.dugme_registracija).setOnClickListener(v -> {
            Bundle rezultat = new Bundle();
            rezultat.putString(AKCIJA, AKCIJA_REGISTRACIJA);
            getParentFragmentManager().setFragmentResult(REZULTAT, rezultat);
        });
        dugmePosaljiPonovo.setOnClickListener(v ->
                viewModel.posaljiAktivacijuPonovo(tekstIz(unosIdentifikator), tekstIz(unosLozinka)));
        view.findViewById(R.id.dugme_nazad).setOnClickListener(v -> viewModel.nazadNaPrijavu());
        view.findViewById(R.id.dugme_zaboravljena).setOnClickListener(v ->
                ResetLozinkeDialog.prikazi(getChildFragmentManager(), tekstIz(unosIdentifikator)));
        ResetLozinkeDialog.slusajSlanje(getChildFragmentManager(), getViewLifecycleOwner(), viewModel::resetPoslat);
        View resetPoruka = view.findViewById(R.id.reset_poruka);
        viewModel.getResetPoslat().observe(getViewLifecycleOwner(), poslat ->
                resetPoruka.setVisibility(poslat ? View.VISIBLE : View.GONE));

        viewModel.getIdentifikatorPrazan().observe(getViewLifecycleOwner(), prazno ->
                poljeIdentifikator.setError(prazno ? getString(R.string.nalog_greska_obavezno) : null));
        viewModel.getLozinkaPrazna().observe(getViewLifecycleOwner(), prazno ->
                poljeLozinka.setError(prazno ? getString(R.string.nalog_greska_obavezno) : null));
        viewModel.getGreska().observe(getViewLifecycleOwner(), this::prikaziGresku);
        viewModel.getUcitavanje().observe(getViewLifecycleOwner(), ucitava -> {
            ucitavanje.setVisibility(ucitava ? View.VISIBLE : View.GONE);
            dugmePrijavi.setEnabled(!ucitava);
            dugmePosaljiPonovo.setEnabled(!ucitava);
        });
        viewModel.getNepotvrdjen().observe(getViewLifecycleOwner(), jeste -> {
            unos.setVisibility(jeste ? View.GONE : View.VISIBLE);
            nepotvrdjen.setVisibility(jeste ? View.VISIBLE : View.GONE);
            if (jeste) {
                sakrijTastaturu();
            }
        });
        viewModel.getAktivacija().observe(getViewLifecycleOwner(), aktivacija -> {
            if (aktivacija == null) {
                aktivacijaPoruka.setVisibility(View.GONE);
                return;
            }
            aktivacijaPoruka.setText(aktivacija == PrijavaViewModel.Aktivacija.POSLATA
                    ? R.string.prijava_aktivacija_poslata : R.string.prijava_vec_potvrdjen);
            aktivacijaPoruka.setVisibility(View.VISIBLE);
        });
        viewModel.getPrijavljen().observe(getViewLifecycleOwner(), this::javiPrijavu);
    }

    private void prijavi() {
        viewModel.prijavi(tekstIz(unosIdentifikator), tekstIz(unosLozinka));
    }

    private void javiPrijavu(@Nullable Korisnik korisnik) {
        if (korisnik == null) {
            return;
        }
        // Posle prijave se prelazi na drugi ekran, a tastatura bi ostala otvorena preko njega
        sakrijTastaturu();
        Bundle rezultat = new Bundle();
        rezultat.putString(AKCIJA, AKCIJA_PRIJAVLJEN);
        rezultat.putString(UID, korisnik.getId());
        rezultat.putString(KORISNICKO_IME, korisnik.getKorisnickoIme());
        rezultat.putString(ULOGA, korisnik.getUloga().name());
        getParentFragmentManager().setFragmentResult(REZULTAT, rezultat);
        viewModel.prijavaObradjena();
    }

    private void sakrijTastaturu() {
        WindowCompat.getInsetsController(requireActivity().getWindow(), requireView())
                .hide(WindowInsetsCompat.Type.ime());
    }

    private void prikaziGresku(@Nullable Razlog razlog) {
        greska.setVisibility(View.GONE);
        greskaAktivacija.setVisibility(View.GONE);
        if (razlog == null) {
            return;
        }
        // Greska pri ponovnom slanju se prikazuje na panelu za aktivaciju
        TextView polje = nepotvrdjen.getVisibility() == View.VISIBLE ? greskaAktivacija : greska;
        polje.setText(poruka(razlog));
        polje.setVisibility(View.VISIBLE);
    }

    @StringRes
    private static int poruka(Razlog razlog) {
        switch (razlog) {
            case POGRESNI_PODACI: return R.string.nalog_greska_pogresni_podaci;
            case NALOG_OBRISAN: return R.string.nalog_greska_nalog_obrisan;
            case REGISTRACIJA_NIJE_ZAVRSENA: return R.string.nalog_greska_registracija_nije_zavrsena;
            case PREVISE_POKUSAJA: return R.string.nalog_greska_previse_pokusaja;
            case NEMA_MREZE: return R.string.nalog_greska_nema_mreze;
            default: return R.string.nalog_greska_nepoznata;
        }
    }

    private static String tekstIz(TextInputEditText unos) {
        return unos.getText() == null ? "" : unos.getText().toString();
    }

    private static void brisiGreskuPriKucanju(TextInputEditText unos, TextInputLayout polje) {
        unos.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                polje.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
