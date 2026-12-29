package rs.ac.uns.ftn.siit.recepti.ui.slike;

import android.graphics.Bitmap;
import android.widget.ImageView;
import android.content.Context;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import rs.ac.uns.ftn.siit.recepti.R;
import rs.ac.uns.ftn.siit.recepti.data.repository.SlikaRepository;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

public final class PrikazSlike {

    private PrikazSlike() {
    }

    // Uvecana slika, na klik na umanjenu
    public static void prikaziVeliku(Context context, String slikaId) {
        ImageView velika = new ImageView(context);
        velika.setAdjustViewBounds(true);
        prikazi(velika, slikaId, false);
        new MaterialAlertDialogBuilder(context)
                .setView(velika)
                .setPositiveButton(R.string.recept_zatvori, null)
                .show();
    }

    // mala = true u listama i za sicice, false na detaljima.
    public static void prikazi(ImageView pogled, String slikaId, boolean mala) {
        // U RecyclerView-u se isti ImageView ponovo koristi; slika koja stigne kasno ne sme da prepise noviju
        pogled.setTag(R.id.slika_id, slikaId);
        pogled.setImageDrawable(null);
        if (slikaId == null) {
            return;
        }
        SlikaRepository.getInstance().ucitaj(slikaId, mala, new Callback<Bitmap>() {
            @Override
            public void uspeh(Bitmap slika) {
                if (slikaId.equals(pogled.getTag(R.id.slika_id))) {
                    pogled.setImageBitmap(slika);
                }
            }

            @Override
            public void greska(Exception e) {
            }
        });
    }
}
