package rs.ac.uns.ftn.siit.recepti.ui.zajednicko;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;

public final class PrikazBrenda {
    private PrikazBrenda() { }

    public static void oboji(TextView tekst, Namirnica namirnica, ColorStateList obicnaBoja) {
        if (!namirnica.jeBrendirana()) {
            tekst.setTextColor(obicnaBoja);
            return;
        }
        int boja = ContextCompat.getColor(tekst.getContext(), R.color.brendirana_namirnica);
        if (namirnica.getBojaTeksta() != null) {
            try { boja = Color.parseColor(namirnica.getBojaTeksta()); }
            catch (IllegalArgumentException ignored) { }
        }
        tekst.setTextColor(boja);
    }
}
