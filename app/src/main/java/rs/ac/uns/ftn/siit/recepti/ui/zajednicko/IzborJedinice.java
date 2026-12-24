package rs.ac.uns.ftn.siit.recepti.ui.zajednicko;

import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.Nullable;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Padajuca lista sa svim mernim jedinicama, za forme u kojima se unosi kolicina.
public final class IzborJedinice {

    private IzborJedinice() {
    }

    public static void pripremi(Spinner izbor, @Nullable MernaJedinica izabrana) {
        MernaJedinica[] jedinice = MernaJedinica.values();
        String[] oznake = new String[jedinice.length];
        for (int i = 0; i < jedinice.length; i++) {
            oznake[i] = izbor.getContext().getString(jedinice[i].getOznakaResId());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(izbor.getContext(),
                android.R.layout.simple_spinner_item, oznake);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        izbor.setAdapter(adapter);
        if (izabrana != null) {
            izbor.setSelection(izabrana.ordinal());
        }
    }

    public static MernaJedinica procitaj(Spinner izbor) {
        return MernaJedinica.values()[izbor.getSelectedItemPosition()];
    }
}