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
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.util.Tastatura;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga.Greska;

public class RegistracijaFragment extends Fragment {

    private RegistracijaViewModel viewModel;

    private TextInputLayout poljeIme;
    private TextInputLayout poljeEmail;
    private TextInputLayout poljeLozinka;
    private TextInputLayout poljePonovljena;
    private TextInputEditText unosIme;
    private TextInputEditText unosEmail;
    private TextInputEditText unosLozinka;
    private TextInputEditText unosPonovljena;
    private TextView greska;
    private MaterialButton dugmeRegistruj;
    private View ucitavanje;
    private View unos;
    private View uspeh;
    private TextView uspehPoruka;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_registracija, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(RegistracijaViewModel.class);

        poljeIme = view.findViewById(R.id.polje_korisnicko_ime);
        poljeEmail = view.findViewById(R.id.polje_email);
        poljeLozinka = view.findViewById(R.id.polje_lozinka);
        poljePonovljena = view.findViewById(R.id.polje_ponovljena_lozinka);
        unosIme = view.findViewById(R.id.unos_korisnicko_ime);
        unosEmail = view.findViewById(R.id.unos_email);
        unosLozinka = view.findViewById(R.id.unos_lozinka);
        unosPonovljena = view.findViewById(R.id.unos_ponovljena_lozinka);
        greska = view.findViewById(R.id.greska);
        dugmeRegistruj = view.findViewById(R.id.dugme_registruj);
        ucitavanje = view.findViewById(R.id.ucitavanje);
        unos = view.findViewById(R.id.unos);
        uspeh = view.findViewById(R.id.uspeh);
        uspehPoruka = view.findViewById(R.id.uspeh_poruka);

        brisiGreskuPriKucanju(unosIme, poljeIme);
        brisiGreskuPriKucanju(unosEmail, poljeEmail);
        brisiGreskuPriKucanju(unosLozinka, poljeLozinka);
        brisiGreskuPriKucanju(unosPonovljena, poljePonovljena);

        dugmeRegistruj.setOnClickListener(v -> registruj());
        unosPonovljena.setOnEditorActionListener((v, akcija, dogadjaj) -> {
            if (akcija == EditorInfo.IME_ACTION_DONE || Tastatura.jeEnter(dogadjaj)) {
                registruj();
                return true;
            }
            return false;
        });
        // Na registraciju se dolazi sa ekrana za prijavu, pa je povratak isto sto i "Na prijavu"
        view.findViewById(R.id.dugme_na_prijavu).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());

        viewModel.getGreskePolja().observe(getViewLifecycleOwner(), greske -> {
            poljeIme.setError(tekst(greske.korisnickoIme));
            poljeEmail.setError(tekst(greske.email));
            poljeLozinka.setError(tekst(greske.lozinka));
            poljePonovljena.setError(tekst(greske.ponovljenaLozinka));
        });
        viewModel.getGreska().observe(getViewLifecycleOwner(), this::prikaziGresku);
        viewModel.getUcitavanje().observe(getViewLifecycleOwner(), ucitava -> {
            ucitavanje.setVisibility(ucitava ? View.VISIBLE : View.GONE);
            dugmeRegistruj.setEnabled(!ucitava);
        });
        viewModel.getPoslatNaEmail().observe(getViewLifecycleOwner(), email -> {
            if (email != null) {
                unos.setVisibility(View.GONE);
                uspeh.setVisibility(View.VISIBLE);
                uspehPoruka.setText(getString(R.string.registracija_uspeh, email));
            }
        });
    }

    private void registruj() {
        viewModel.registruj(tekstIz(unosIme), tekstIz(unosEmail), tekstIz(unosLozinka), tekstIz(unosPonovljena));
    }

    private void prikaziGresku(NalogException.Razlog razlog) {
        greska.setVisibility(View.GONE);
        if (razlog == null) {
            return;
        }
        switch (razlog) {
            case KORISNICKO_IME_ZAUZETO:
                poljeIme.setError(getString(R.string.nalog_greska_ime_zauzeto));
                break;
            case EMAIL_ZAUZET:
                poljeEmail.setError(getString(R.string.nalog_greska_email_zauzet));
                break;
            case EMAIL_NEISPRAVAN:
                poljeEmail.setError(getString(R.string.nalog_greska_email));
                break;
            case SLABA_LOZINKA:
                poljeLozinka.setError(getString(R.string.nalog_greska_slaba_lozinka));
                break;
            case NEMA_MREZE:
                prikaziOpstuGresku(R.string.nalog_greska_nema_mreze);
                break;
            default:
                prikaziOpstuGresku(R.string.nalog_greska_nepoznata);
        }
    }

    private void prikaziOpstuGresku(@StringRes int poruka) {
        greska.setText(poruka);
        greska.setVisibility(View.VISIBLE);
    }

    @Nullable
    private String tekst(@Nullable Greska greska) {
        if (greska == null) {
            return null;
        }
        switch (greska) {
            case OBAVEZNO: return getString(R.string.nalog_greska_obavezno);
            case KORISNICKO_IME_DUZINA: return getString(R.string.nalog_greska_ime_duzina);
            case KORISNICKO_IME_ZNAKOVI: return getString(R.string.nalog_greska_ime_znakovi);
            case EMAIL_NEISPRAVAN: return getString(R.string.nalog_greska_email);
            case LOZINKA_DUZINA: return getString(R.string.nalog_greska_lozinka_duzina);
            case LOZINKA_SLOVO_I_BROJ: return getString(R.string.nalog_greska_lozinka_slovo_broj);
            case LOZINKE_SE_RAZLIKUJU: return getString(R.string.nalog_greska_lozinke_razlicite);
            default: return null;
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
