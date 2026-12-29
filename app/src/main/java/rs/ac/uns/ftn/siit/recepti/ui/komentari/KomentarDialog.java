package rs.ac.uns.ftn.siit.recepti.ui.komentari;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.annotation.SuppressLint;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;
import rs.ac.uns.ftn.siit.recepti.ui.slike.IzborSlike;
import rs.ac.uns.ftn.siit.recepti.ui.slike.PrikazSlike;

// Forma za nov komentar, odgovor i izmenu. Otvara se iz DiskusijaFragment, na dnu ekrana,
// pa se diskusija i dalje vidi iznad nje.
public class KomentarDialog extends BottomSheetDialogFragment {

    private static final String KOMENTAR_ID = "komentarId";
    private static final String RODITELJ_ID = "roditeljId";
    private static final String KOME = "kome";
    private static final String CITAT = "citat";
    private static final String TEKST = "tekst";
    private static final String SLIKE = "slike";

    private DiskusijaViewModel viewModel;
    private SlikeKomentaraViewModel slike;
    private final IzborSlike izborSlike = new IzborSlike(this, SlikeKomentaraViewModel.MAX_SLIKA,
            uri -> slike.dodaj(requireContext(), uri));
    private TextInputLayout poljeTekst;
    private EditText unosTekst;
    private View okvirSlika;
    private LinearLayout prikazSlika;
    private Button dugmeSlike;
    private Button dugmeOtkazi;
    private Button dugmeSacuvaj;
    private Toast porukaSlike;

    public KomentarDialog() {
        super(R.layout.dialog_komentar);
    }

    public static KomentarDialog novi() {
        return napravi(new Bundle());
    }

    public static KomentarDialog odgovor(Komentar roditelj) {
        Bundle argumenti = new Bundle();
        argumenti.putString(RODITELJ_ID, roditelj.getId());
        argumenti.putString(KOME, roditelj.getAutorKorisnickoIme());
        argumenti.putString(CITAT, roditelj.getTekst());
        return napravi(argumenti);
    }

    public static KomentarDialog izmena(Komentar komentar) {
        Bundle argumenti = new Bundle();
        argumenti.putString(KOMENTAR_ID, komentar.getId());
        argumenti.putString(TEKST, komentar.getTekst());
        argumenti.putStringArrayList(SLIKE, new ArrayList<>(komentar.getSlikeIds()));
        return napravi(argumenti);
    }

    private static KomentarDialog napravi(Bundle argumenti) {
        KomentarDialog dialog = new KomentarDialog();
        dialog.setArguments(argumenti);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        // Slucajan dodir ili prevlacenje ne sme da obrise tekst koji je korisnik napisao
        dialog.setCanceledOnTouchOutside(false);
        dialog.getBehavior().setDraggable(false);
        // Forma se odmah otvara cela, a ne samo do pola
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        Window prozor = dialog.getWindow();
        if (prozor != null) {
            // Tastatura se otvara sama i podize formu iznad sebe
            prozor.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        return dialog;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireParentFragment()).get(DiskusijaViewModel.class);
        slike = new ViewModelProvider(this).get(SlikeKomentaraViewModel.class);
        poljeTekst = view.findViewById(R.id.polje_komentar);
        unosTekst = view.findViewById(R.id.unos_komentar);
        okvirSlika = view.findViewById(R.id.forma_okvir_slika);
        prikazSlika = view.findViewById(R.id.forma_slike);
        dugmeSlike = view.findViewById(R.id.dugme_slike_komentara);
        dugmeOtkazi = view.findViewById(R.id.dugme_otkazi_komentar);
        dugmeSacuvaj = view.findViewById(R.id.dugme_sacuvaj_komentar);

        TextView naslov = view.findViewById(R.id.komentar_naslov);
        naslov.setText(naslov());
        String citat = requireArguments().getString(CITAT);
        TextView prikazCitata = view.findViewById(R.id.komentar_citat);
        prikazCitata.setText(citat);
        prikazCitata.setVisibility(citat == null ? View.GONE : View.VISIBLE);

        if (savedInstanceState == null) {
            unosTekst.setText(requireArguments().getString(TEKST));
            // Kod izmene se nastavlja od kraja teksta
            unosTekst.setSelection(unosTekst.length());
            viewModel.ocistiCuvanje();
        }
        unosTekst.requestFocus();
        // Kada je tekst duzi od polja, prevlacenje pomera tekst, a ne celu formu
        unosTekst.setOnTouchListener((polje, dodir) -> {
            if (polje.canScrollVertically(1) || polje.canScrollVertically(-1)) {
                polje.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });

        dugmeSacuvaj.setText(jeIzmena() ? R.string.sacuvaj : R.string.komentar_objavi);
        dugmeSacuvaj.setOnClickListener(v -> sacuvaj());
        dugmeOtkazi.setOnClickListener(v -> dismiss());

        List<String> pocetne = requireArguments().getStringArrayList(SLIKE);
        slike.postavi(pocetne == null ? new ArrayList<>() : pocetne);
        dugmeSlike.setOnClickListener(v -> izborSlike.prikazi());
        slike.getSlike().observe(getViewLifecycleOwner(), this::prikaziSlike);
        slike.getOtpremanje().observe(getViewLifecycleOwner(), broj -> osveziDugmad());
        slike.getGreska().observe(getViewLifecycleOwner(), this::greskaSlike);
        viewModel.getCuvanje().observe(getViewLifecycleOwner(), this::cuvanje);
    }

    private void prikaziSlike(List<String> slikeIds) {
        prikazSlika.removeAllViews();
        okvirSlika.setVisibility(slikeIds.isEmpty() ? View.GONE : View.VISIBLE);
        for (String slikaId : slikeIds) {
            View umanjena = getLayoutInflater().inflate(R.layout.item_slika_komentara, prikazSlika, false);
            PrikazSlike.prikazi(umanjena.findViewById(R.id.slika), slikaId, true);
            View ukloni = umanjena.findViewById(R.id.ukloni);
            ukloni.setVisibility(View.VISIBLE);
            ukloni.setOnClickListener(v -> {
                if (!cuvaSe()) {
                    slike.ukloni(slikaId);
                }
            });
            prikazSlika.addView(umanjena);
        }
        osveziDugmad();
    }

    private boolean cuvaSe() {
        return viewModel.getCuvanje().getValue() == DiskusijaViewModel.Cuvanje.U_TOKU;
    }

    // Komentar ne moze da se objavi dok se slike otpremaju, jer njihovi id-jevi jos ne postoje
    private void osveziDugmad() {
        boolean otpremaSe = slike.getOtpremanje().getValue() > 0;
        int broj = slike.getSlike().getValue().size();
        dugmeSlike.setText(otpremaSe
                ? getString(R.string.komentar_slike_otpremanje)
                : getString(R.string.komentar_slike, broj, SlikeKomentaraViewModel.MAX_SLIKA));
        dugmeSlike.setEnabled(!cuvaSe() && !otpremaSe && broj < SlikeKomentaraViewModel.MAX_SLIKA);
        dugmeSacuvaj.setEnabled(!cuvaSe() && !otpremaSe);
        dugmeOtkazi.setEnabled(!cuvaSe());
    }

    private void greskaSlike(@Nullable SlikeKomentaraViewModel.Greska greska) {
        if (greska == null) {
            return;
        }
        // Greska moze da stigne za vise slika odjednom, a dovoljna je jedna poruka
        if (porukaSlike != null) {
            porukaSlike.cancel();
        }
        porukaSlike = Toast.makeText(requireContext(), greska == SlikeKomentaraViewModel.Greska.PREVISE_SLIKA
                ? R.string.komentar_previse_slika
                : R.string.forma_slika_nije_sacuvana, Toast.LENGTH_LONG);
        porukaSlike.show();
        slike.greskaPrikazana();
    }

    private boolean jeIzmena() {
        return requireArguments().getString(KOMENTAR_ID) != null;
    }

    private String naslov() {
        if (jeIzmena()) {
            return getString(R.string.komentar_izmena_naslov);
        }
        String kome = requireArguments().getString(KOME);
        return kome == null
                ? getString(R.string.komentar_novi_naslov)
                : getString(R.string.komentar_odgovor_naslov, kome);
    }

    private void sacuvaj() {
        String tekst = unosTekst.getText().toString().trim();
        if (tekst.isEmpty()) {
            poljeTekst.setError(getString(R.string.komentar_prazan));
            return;
        }
        poljeTekst.setError(null);
        List<String> slikeIds = slike.getSlike().getValue();
        if (!jeIzmena()) {
            viewModel.dodaj(tekst, slikeIds, requireArguments().getString(RODITELJ_ID));
        } else if (tekst.equals(requireArguments().getString(TEKST)) && !slike.promenjene()) {
            // Nista nije promenjeno, pa komentar ne treba oznaciti kao izmenjen
            dismiss();
        } else {
            viewModel.izmeni(requireArguments().getString(KOMENTAR_ID), tekst, slikeIds);
        }
    }

    private void cuvanje(@Nullable DiskusijaViewModel.Cuvanje stanje) {
        // Dok se komentar upisuje, forma ne moze da se zatvori ni da se posalje dva puta
        boolean uToku = stanje == DiskusijaViewModel.Cuvanje.U_TOKU;
        slike.setCuvaSe(uToku);
        osveziDugmad();
        unosTekst.setEnabled(!uToku);
        setCancelable(!uToku);

        if (stanje == DiskusijaViewModel.Cuvanje.USPELO) {
            slike.komentarSacuvan();
            Toast.makeText(requireContext(), R.string.komentar_sacuvan, Toast.LENGTH_SHORT).show();
            dismiss();
        } else if (stanje == DiskusijaViewModel.Cuvanje.NEUSPELO) {
            poljeTekst.setError(getString(R.string.komentar_nije_sacuvan));
        }
    }
}