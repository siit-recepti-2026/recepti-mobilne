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
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaNaloga.Greska;
import rs.ac.uns.ftn.siit.recepti.util.Tastatura;

// Mejl za novu lozinku; samu lozinku korisnik postavlja na Firebase stranici iz mejla.
public class ResetLozinkeDialog extends DialogFragment {

    private static final String OZNAKA = "reset_lozinke";
    private static final String KLJUC_REZULTATA = "reset_lozinke_rezultat";
    private static final String ARG_EMAIL = "email";

    private ResetLozinkeViewModel viewModel;

    private TextInputLayout poljeEmail;
    private TextInputEditText unosEmail;
    private TextView greska;
    private View ucitavanje;

    // Ako je na prijavi vec upisan email, ne mora da se kuca ponovo
    public static void prikazi(FragmentManager manager, String unetIdentifikator) {
        ResetLozinkeDialog dijalog = new ResetLozinkeDialog();
        Bundle argumenti = new Bundle();
        String unos = unetIdentifikator.trim();
        argumenti.putString(ARG_EMAIL, ValidacijaNaloga.jeEmail(unos) ? unos : "");
        dijalog.setArguments(argumenti);
        dijalog.show(manager, OZNAKA);
    }

    public static void slusajSlanje(FragmentManager manager, LifecycleOwner vlasnik, Runnable slusalac) {
        manager.setFragmentResultListener(KLJUC_REZULTATA, vlasnik, (kljuc, rezultat) -> slusalac.run());
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ResetLozinkeViewModel.class);

        View pogled = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_reset_lozinke, null);
        poljeEmail = pogled.findViewById(R.id.polje_email);
        unosEmail = pogled.findViewById(R.id.unos_email);
        greska = pogled.findViewById(R.id.greska);
        ucitavanje = pogled.findViewById(R.id.ucitavanje);
        if (savedInstanceState == null) {
            unosEmail.setText(requireArguments().getString(ARG_EMAIL));
        }

        unosEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                poljeEmail.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        unosEmail.setOnEditorActionListener((v, akcija, dogadjaj) -> {
            if (akcija == EditorInfo.IME_ACTION_DONE || Tastatura.jeEnter(dogadjaj)) {
                posalji();
                return true;
            }
            return false;
        });

        AlertDialog dijalog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.reset_naslov)
                .setView(pogled)
                .setNegativeButton(R.string.otkazi, null)
                .setPositiveButton(R.string.reset_posalji, null)
                .create();
        // Podrazumevano dugme bi zatvorilo dijalog i kad email nije ispravan
        dijalog.setOnShowListener(d -> {
            dugmePosalji().setOnClickListener(v -> posalji());
            dugmePosalji().setEnabled(!Boolean.TRUE.equals(viewModel.getUcitavanje().getValue()));
        });

        viewModel.getGreskaEmaila().observe(this, g -> poljeEmail.setError(tekst(g)));
        viewModel.getGreska().observe(this, razlog -> {
            greska.setVisibility(razlog == null ? View.GONE : View.VISIBLE);
            if (razlog != null) {
                greska.setText(poruka(razlog));
            }
        });
        viewModel.getUcitavanje().observe(this, ucitava -> {
            ucitavanje.setVisibility(ucitava ? View.VISIBLE : View.GONE);
            Button dugme = dugmePosalji();
            if (dugme != null) {
                dugme.setEnabled(!ucitava);
            }
        });
        viewModel.getPoslat().observe(this, poslat -> {
            if (poslat) {
                getParentFragmentManager().setFragmentResult(KLJUC_REZULTATA, new Bundle());
                dismiss();
            }
        });
        return dijalog;
    }

    @Nullable
    private Button dugmePosalji() {
        AlertDialog dijalog = (AlertDialog) getDialog();
        return dijalog == null ? null : dijalog.getButton(DialogInterface.BUTTON_POSITIVE);
    }

    private void posalji() {
        viewModel.posalji(unosEmail.getText() == null ? "" : unosEmail.getText().toString());
    }

    @Nullable
    private String tekst(@Nullable Greska greska) {
        if (greska == null) {
            return null;
        }
        return getString(greska == Greska.OBAVEZNO ? R.string.nalog_greska_obavezno : R.string.nalog_greska_email);
    }

    @StringRes
    private static int poruka(Razlog razlog) {
        switch (razlog) {
            case EMAIL_NEISPRAVAN: return R.string.nalog_greska_email;
            case PREVISE_POKUSAJA: return R.string.nalog_greska_previse_pokusaja;
            case NEMA_MREZE: return R.string.nalog_greska_nema_mreze;
            default: return R.string.nalog_greska_nepoznata;
        }
    }
}
