package rs.ac.uns.ftn.siit.recepti.ui.navigacija;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import rs.ac.uns.ftn.siit.recepti.R;

public abstract class PraznaCelinaFragment extends Fragment {
    private final int naslov;

    protected PraznaCelinaFragment(@StringRes int naslov) {
        super(R.layout.fragment_prazna_celina);
        this.naslov = naslov;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextView tekst = view.findViewById(R.id.naslov_celine);
        tekst.setText(naslov);
    }
}
