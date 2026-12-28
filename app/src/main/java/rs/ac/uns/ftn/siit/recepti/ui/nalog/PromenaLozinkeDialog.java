package rs.ac.uns.ftn.siit.recepti.ui.nalog;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.domain.NalogException.Razlog;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga.Greska;
import rs.ac.uns.ftn.siit.recepti.util.Tastatura;

// Dijalog ostaje otvoren dok promena ne uspe, da bi se greske videle uz polja.
public class PromenaLozinkeDialog extends DialogFragment {

    private static final String OZNAKA = "promena_lozinke";
    private static final String KLJUC_REZULTATA = "promena_lozinke_rezultat";

    private PromenaLozinkeViewModel viewModel;

    private TextInputLayout poljeStara;
    private TextInputLayout poljeNova;
    private TextInputLayout poljePonovljena;
    private TextInputEditText unosStara;
    private TextInputEditText unosNova;
    private TextInputEditText unosPonovljena;
    private TextView greska;
    private View ucitavanje;

    public static void prikazi(FragmentManager manager) {
        new PromenaLozinkeDialog().show(manager, OZNAKA);
    }

    public static void slusajPromenu(FragmentManager manager, LifecycleOwner vlasnik, Runnable slusalac) {
        manager.setFragmentResultListener(KLJUC_REZULTATA, vlasnik, (kljuc, rezultat) -> slusalac.run());
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(PromenaLozinkeViewModel.class);

        View pogled = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_promena_lozinke, null);
        poljeStara = pogled.findViewById(R.id.polje_stara);
        poljeNova = pogled.findViewById(R.id.polje_nova);
        poljePonovljena = pogled.findViewById(R.id.polje_ponovljena);
        unosStara = pogled.findViewById(R.id.unos_stara);
        unosNova = pogled.findViewById(R.id.unos_nova);
        unosPonovljena = pogled.findViewById(R.id.unos_ponovljena);
        greska = pogled.findViewById(R.id.greska);
        ucitavanje = pogled.findViewById(R.id.ucitavanje);

        brisiGreskuPriKucanju(unosStara, poljeStara);
        brisiGreskuPriKucanju(unosNova, poljeNova);
        brisiGreskuPriKucanju(unosPonovljena, poljePonovljena);
        unosPonovljena.setOnEditorActionListener((v, akcija, dogadjaj) -> {
            if (akcija == EditorInfo.IME_ACTION_DONE || Tastatura.jeEnter(dogadjaj)) {
                promeni();
                return true;
            }
            return false;
        });

        AlertDialog dijalog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.lozinka_naslov)
                .setView(pogled)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.lozinka_promeni, null)
                .create();
        // Podrazumevano dugme bi zatvorilo dijalog i kad unos nije ispravan
        dijalog.setOnShowListener(d -> {
            dugmePromeni().setOnClickListener(v -> promeni());
            dugmePromeni().setEnabled(!Boolean.TRUE.equals(viewModel.getUcitavanje().getValue()));
        });

        viewModel.getGreskePolja().observe(this, greske -> {
            poljeStara.setError(tekst(greske.stara));
            poljeNova.setError(tekst(greske.nova));
            poljePonovljena.setError(tekst(greske.ponovljena));
        });
        viewModel.getGreska().observe(this, this::prikaziGresku);
        viewModel.getUcitavanje().observe(this, ucitava -> {
            ucitavanje.setVisibility(ucitava ? View.VISIBLE : View.GONE);
            Button dugme = dugmePromeni();
            if (dugme != null) {
                dugme.setEnabled(!ucitava);
            }
        });
        viewModel.getPromenjena().observe(this, promenjena -> {
            if (promenjena) {
                getParentFragmentManager().setFragmentResult(KLJUC_REZULTATA, new Bundle());
                dismiss();
            }
        });
        return dijalog;
    }

    @Nullable
    private Button dugmePromeni() {
        AlertDialog dijalog = (AlertDialog) getDialog();
        return dijalog == null ? null : dijalog.getButton(DialogInterface.BUTTON_POSITIVE);
    }

    private void promeni() {
        viewModel.promeni(tekstIz(unosStara), tekstIz(unosNova), tekstIz(unosPonovljena));
    }

    private void prikaziGresku(@Nullable Razlog razlog) {
        greska.setVisibility(View.GONE);
        if (razlog == null) {
            return;
        }
        if (razlog == Razlog.POGRESNA_STARA_LOZINKA) {
            poljeStara.setError(getString(R.string.nalog_greska_stara_lozinka));
            return;
        }
        greska.setText(poruka(razlog));
        greska.setVisibility(View.VISIBLE);
    }

    @StringRes
    private static int poruka(Razlog razlog) {
        switch (razlog) {
            case SLABA_LOZINKA: return R.string.nalog_greska_slaba_lozinka;
            case PREVISE_POKUSAJA: return R.string.nalog_greska_previse_pokusaja;
            case NEMA_MREZE: return R.string.nalog_greska_nema_mreze;
            default: return R.string.nalog_greska_nepoznata;
        }
    }

    @Nullable
    private String tekst(@Nullable Greska greska) {
        if (greska == null) {
            return null;
        }
        switch (greska) {
            case OBAVEZNO: return getString(R.string.nalog_greska_obavezno);
            case LOZINKA_DUZINA: return getString(R.string.nalog_greska_lozinka_duzina);
            case LOZINKA_SLOVO_I_BROJ: return getString(R.string.nalog_greska_lozinka_slovo_broj);
            case LOZINKE_SE_RAZLIKUJU: return getString(R.string.nalog_greska_lozinke_razlicite);
            case ISTA_LOZINKA: return getString(R.string.nalog_greska_ista_lozinka);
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
