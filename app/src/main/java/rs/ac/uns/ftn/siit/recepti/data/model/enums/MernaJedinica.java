package rs.ac.uns.ftn.siit.recepti.data.model.enums;

import androidx.annotation.StringRes;

import rs.ac.uns.ftn.siit.recepti.R;

public enum MernaJedinica {
    GRAM(R.string.jedinica_gram),
    KILOGRAM(R.string.jedinica_kilogram),
    MILILITAR(R.string.jedinica_mililitar),
    LITAR(R.string.jedinica_litar),
    KOMAD(R.string.jedinica_komad),
    KASIKA(R.string.jedinica_kasika),
    KASICICA(R.string.jedinica_kasicica),
    SOLJA(R.string.jedinica_solja),
    PAKOVANJE(R.string.jedinica_pakovanje);

    @StringRes
    private final int oznakaResId;

    MernaJedinica(@StringRes int oznakaResId) {
        this.oznakaResId = oznakaResId;
    }

    @StringRes
    public int getOznakaResId() {
        return oznakaResId;
    }
}