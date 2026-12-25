package rs.ac.uns.ftn.siit.recepti.ui.lokacija;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;

public final class PrikazLokacije {

    private PrikazLokacije() {
    }

    // "Novi Sad, Vojvodina, Srbija"; isti naziv se ne ponavlja (npr. grad i region Beograd).
    @Nullable
    public static String tekst(@Nullable Lokacija lokacija) {
        if (lokacija == null) {
            return null;
        }
        List<String> delovi = new ArrayList<>();
        for (String deo : new String[]{lokacija.getGrad(), lokacija.getRegion(), lokacija.getDrzava()}) {
            if (deo != null && !deo.trim().isEmpty() && !delovi.contains(deo.trim())) {
                delovi.add(deo.trim());
            }
        }
        return delovi.isEmpty() ? null : String.join(", ", delovi);
    }
}
