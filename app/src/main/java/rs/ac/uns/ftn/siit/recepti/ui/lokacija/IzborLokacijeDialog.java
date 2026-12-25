package rs.ac.uns.ftn.siit.recepti.ui.lokacija;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.LifecycleOwner;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.util.Tastatura;
import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.repository.LokacijaRepository;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Izbor mesta pretragom po nazivu. Koristi se za region na profilu, a moze i za poreklo recepta.
public class IzborLokacijeDialog extends DialogFragment {

    public interface Slusalac {
        // null znaci da je korisnik uklonio lokaciju
        void izabrana(@Nullable Lokacija lokacija);
    }

    private static final String OZNAKA = "izbor_lokacije";
    private static final String KLJUC_REZULTATA = "izbor_lokacije_rezultat";
    private static final String ARG_MOZE_UKLONITI = "mozeUkloniti";
    private static final String UKLONJENA = "uklonjena";
    private static final String DRZAVA = "drzava";
    private static final String REGION = "region";
    private static final String GRAD = "grad";
    private static final String LAT = "lat";
    private static final String LNG = "lng";

    private final LokacijaRepository lokacije = LokacijaRepository.getInstance();

    private TextInputLayout poljeUpit;
    private TextInputEditText unosUpit;
    private View ucitavanje;
    private TextView poruka;
    private LinearLayout pogoci;
    private View dugmeKakoJeUpisano;

    public static void prikazi(FragmentManager manager, boolean mozeUkloniti) {
        IzborLokacijeDialog dijalog = new IzborLokacijeDialog();
        Bundle argumenti = new Bundle();
        argumenti.putBoolean(ARG_MOZE_UKLONITI, mozeUkloniti);
        dijalog.setArguments(argumenti);
        dijalog.show(manager, OZNAKA);
    }

    public static void slusajIzbor(FragmentManager manager, LifecycleOwner vlasnik, Slusalac slusalac) {
        manager.setFragmentResultListener(KLJUC_REZULTATA, vlasnik, (kljuc, rezultat) -> {
            if (rezultat.getBoolean(UKLONJENA)) {
                slusalac.izabrana(null);
                return;
            }
            slusalac.izabrana(new Lokacija(rezultat.getString(DRZAVA), rezultat.getString(REGION),
                    rezultat.getString(GRAD),
                    rezultat.containsKey(LAT) ? rezultat.getDouble(LAT) : null,
                    rezultat.containsKey(LNG) ? rezultat.getDouble(LNG) : null));
        });
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View pogled = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_izbor_lokacije, null);
        poljeUpit = pogled.findViewById(R.id.polje_upit);
        unosUpit = pogled.findViewById(R.id.unos_upit);
        ucitavanje = pogled.findViewById(R.id.ucitavanje);
        poruka = pogled.findViewById(R.id.poruka);
        pogoci = pogled.findViewById(R.id.pogoci);
        dugmeKakoJeUpisano = pogled.findViewById(R.id.dugme_kako_je_upisano);

        poljeUpit.setEndIconOnClickListener(v -> trazi());
        unosUpit.setOnEditorActionListener((v, akcija, dogadjaj) -> {
            if (akcija == EditorInfo.IME_ACTION_SEARCH || Tastatura.jeEnter(dogadjaj)) {
                trazi();
                return true;
            }
            return false;
        });
        dugmeKakoJeUpisano.setOnClickListener(v -> {
            // Bez pretrage nema koordinata, pa se upisani tekst cuva kao region
            vrati(new Lokacija(null, upit(), null, null, null));
        });
        if (!lokacije.pretragaDostupna()) {
            prikaziPoruku(R.string.lokacija_pretraga_nedostupna);
            poljeUpit.setEndIconVisible(false);
            dugmeKakoJeUpisano.setVisibility(View.VISIBLE);
        }

        MaterialAlertDialogBuilder graditelj = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.lokacija_naslov)
                .setView(pogled)
                .setNegativeButton(R.string.otkazi, null);
        if (requireArguments().getBoolean(ARG_MOZE_UKLONITI)) {
            graditelj.setNeutralButton(R.string.lokacija_ukloni, (d, w) -> vrati(null));
        }
        return graditelj.create();
    }

    private void trazi() {
        String upit = upit();
        if (upit.isEmpty()) {
            poljeUpit.setError(getString(R.string.nalog_greska_obavezno));
            return;
        }
        poljeUpit.setError(null);
        ucitavanje.setVisibility(View.VISIBLE);
        poruka.setVisibility(View.GONE);
        pogoci.removeAllViews();
        lokacije.pretrazi(requireContext(), upit, new Callback<List<Lokacija>>() {
            @Override
            public void uspeh(List<Lokacija> rezultat) {
                if (!isAdded()) {
                    return;
                }
                ucitavanje.setVisibility(View.GONE);
                if (rezultat.isEmpty()) {
                    prikaziPoruku(R.string.lokacija_nema_rezultata);
                }
                dugmeKakoJeUpisano.setVisibility(rezultat.isEmpty() ? View.VISIBLE : View.GONE);
                for (Lokacija lokacija : rezultat) {
                    dodajPogodak(lokacija);
                }
            }

            @Override
            public void greska(Exception e) {
                if (!isAdded()) {
                    return;
                }
                ucitavanje.setVisibility(View.GONE);
                prikaziPoruku(R.string.lokacija_greska);
                dugmeKakoJeUpisano.setVisibility(View.VISIBLE);
            }
        });
    }

    private void dodajPogodak(Lokacija lokacija) {
        TextView red = (TextView) LayoutInflater.from(requireContext())
                .inflate(android.R.layout.simple_list_item_1, pogoci, false);
        red.setText(PrikazLokacije.tekst(lokacija));
        red.setOnClickListener(v -> vrati(lokacija));
        pogoci.addView(red);
    }

    private void prikaziPoruku(@StringRes int tekst) {
        poruka.setText(tekst);
        poruka.setVisibility(View.VISIBLE);
    }

    private String upit() {
        return unosUpit.getText() == null ? "" : unosUpit.getText().toString().trim();
    }

    private void vrati(@Nullable Lokacija lokacija) {
        Bundle rezultat = new Bundle();
        if (lokacija == null) {
            rezultat.putBoolean(UKLONJENA, true);
        } else {
            rezultat.putString(DRZAVA, lokacija.getDrzava());
            rezultat.putString(REGION, lokacija.getRegion());
            rezultat.putString(GRAD, lokacija.getGrad());
            if (lokacija.getLat() != null && lokacija.getLng() != null) {
                rezultat.putDouble(LAT, lokacija.getLat());
                rezultat.putDouble(LNG, lokacija.getLng());
            }
        }
        getParentFragmentManager().setFragmentResult(KLJUC_REZULTATA, rezultat);
        dismiss();
    }
}
