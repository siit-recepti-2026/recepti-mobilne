package rs.ac.uns.ftn.siit.recepti.data.model.enums;

import androidx.annotation.StringRes;

import rs.ac.uns.ftn.siit.recepti.R;

// Iste vrednosti kao TipPripreme na serveru (ISS).
public enum TipPripreme {
    KUVANJE(R.string.tip_pripreme_kuvanje, true),
    PECENJE(R.string.tip_pripreme_pecenje, true),
    PRZENJE(R.string.tip_pripreme_przenje, true),
    DINSTANJE(R.string.tip_pripreme_dinstanje, true),
    GRILOVANJE(R.string.tip_pripreme_grilovanje, true),
    POHOVANJE(R.string.tip_pripreme_pohovanje, true),
    KUVANJE_NA_PARI(R.string.tip_pripreme_kuvanje_na_pari, true),
    BEZ_TERMICKE_OBRADE(R.string.tip_pripreme_bez_termicke_obrade, false),
    OSTALO(R.string.tip_pripreme_ostalo, false);

    @StringRes
    private final int nazivResId;

    // Specifikacija 3.1: trajanje je obavezno za sve tipove osim bez termicke obrade i ostalo.
    private final boolean trajanjeObavezno;

    TipPripreme(@StringRes int nazivResId, boolean trajanjeObavezno) {
        this.nazivResId = nazivResId;
        this.trajanjeObavezno = trajanjeObavezno;
    }

    @StringRes
    public int getNazivResId() {
        return nazivResId;
    }

    public boolean isTrajanjeObavezno() {
        return trajanjeObavezno;
    }
}
