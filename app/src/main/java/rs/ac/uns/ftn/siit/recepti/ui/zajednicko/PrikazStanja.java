package rs.ac.uns.ftn.siit.recepti.ui.zajednicko;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import rs.ac.uns.ftn.siit.recepti.R;

public final class PrikazStanja extends LinearLayout {
    private final View napredak;
    private final TextView poruka;
    private final View ponovi;

    public PrikazStanja(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        inflate(context, R.layout.prikaz_stanja, this);
        napredak = findViewById(R.id.stanje_napredak);
        poruka = findViewById(R.id.stanje_poruka);
        ponovi = findViewById(R.id.stanje_ponovi);
        sakrij();
    }

    public void ucitavanje() { prikazi(getContext().getString(R.string.ucitavanje), true, null); }
    public void prazno(CharSequence tekst) { prikazi(tekst, false, null); }
    public void greska(CharSequence tekst, Runnable akcija) { prikazi(tekst, false, akcija); }
    public void sakrij() { setVisibility(GONE); }

    private void prikazi(CharSequence tekst, boolean ucitava, @Nullable Runnable akcija) {
        setVisibility(VISIBLE);
        napredak.setVisibility(ucitava ? VISIBLE : GONE);
        poruka.setText(tekst);
        ponovi.setVisibility(akcija == null ? GONE : VISIBLE);
        ponovi.setOnClickListener(akcija == null ? null : v -> akcija.run());
    }
}
