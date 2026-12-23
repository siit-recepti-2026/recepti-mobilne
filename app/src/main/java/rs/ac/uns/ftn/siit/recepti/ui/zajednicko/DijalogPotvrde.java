package rs.ac.uns.ftn.siit.recepti.ui.zajednicko;

import android.content.Context;
import androidx.annotation.StringRes;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import rs.ac.uns.ftn.siit.recepti.R;

public final class DijalogPotvrde {
    private DijalogPotvrde() { }

    public static void prikazi(Context context, CharSequence naslov, CharSequence poruka,
                              @StringRes int akcija, Runnable potvrda) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(naslov).setMessage(poruka)
                .setNegativeButton(R.string.otkazi, (dialog, which) -> dialog.dismiss())
                .setPositiveButton(akcija, (dialog, which) -> potvrda.run())
                .show();
    }
}
