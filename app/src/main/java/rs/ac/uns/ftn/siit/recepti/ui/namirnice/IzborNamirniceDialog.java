package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;

/**
 * Zajednički prozor za izbor namirnice.
 * U fragmentu se obe metode pozivaju sa getChildFragmentManager():
 * slusajIzbor u onViewCreated, a prikazi na klik dugmeta.
 */
public class IzborNamirniceDialog extends DialogFragment {

    private static final String OZNAKA = "izbor_namirnice";
    private static final String KLJUC_REZULTATA = "izbor_namirnice_rezultat";
    private static final String ID_NAMIRNICE = "id_namirnice";
    private static final String PORUKA = "poruka";

    public static void prikazi(FragmentManager manager) {
        prikazi(manager, null);
    }

    // poruka se ispisuje iznad liste; null ako nije potrebna
    public static void prikazi(FragmentManager manager, @Nullable String poruka) {
        if (manager.findFragmentByTag(OZNAKA) == null) {
            Bundle argumenti = new Bundle();
            argumenti.putString(PORUKA, poruka);
            IzborNamirniceDialog dialog = new IzborNamirniceDialog();
            dialog.setArguments(argumenti);
            dialog.show(manager, OZNAKA);
        }
    }

    public static void slusajIzbor(FragmentManager manager, LifecycleOwner vlasnik,
                                   IzborNamirniceAdapter.NaIzbor naIzbor) {
        manager.setFragmentResultListener(KLJUC_REZULTATA, vlasnik, (kljuc, rezultat) -> {
            Namirnica namirnica = NamirnicaRepository.getInstance()
                    .pronadjiPoId(rezultat.getString(ID_NAMIRNICE));
            if (namirnica != null) {
                naIzbor.izabrana(namirnica);
            }
        });
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View sadrzaj = requireActivity().getLayoutInflater()
                .inflate(R.layout.dialog_izbor_namirnice, null);
        RecyclerView lista = sadrzaj.findViewById(R.id.listaNamirnica);
        View tekstPrazno = sadrzaj.findViewById(R.id.tekstPrazno);
        EditText poljePretraga = sadrzaj.findViewById(R.id.poljePretraga);

        IzborNamirniceAdapter adapter = new IzborNamirniceAdapter(this::vratiRezultat);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        lista.setAdapter(adapter);

        IzborNamirniceViewModel viewModel =
                new ViewModelProvider(this).get(IzborNamirniceViewModel.class);
        viewModel.getPrikazaneNamirnice().observe(this, namirnice -> {
            adapter.postaviNamirnice(namirnice);
            tekstPrazno.setVisibility(namirnice.isEmpty() ? View.VISIBLE : View.GONE);
        });

        poljePretraga.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable tekst) {
                viewModel.pretrazi(tekst.toString());
            }
        });

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.izbor_namirnice_naslov)
                .setMessage(requireArguments().getString(PORUKA))
                .setView(sadrzaj)
                .setNegativeButton(R.string.otkazi, null)
                .create();
    }

    private void vratiRezultat(Namirnica namirnica) {
        Bundle rezultat = new Bundle();
        rezultat.putString(ID_NAMIRNICE, namirnica.getId());
        getParentFragmentManager().setFragmentResult(KLJUC_REZULTATA, rezultat);
        dismiss();
    }
}