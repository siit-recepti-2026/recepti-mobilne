package rs.ac.uns.ftn.siit.recepti.domain;

import androidx.annotation.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;

// Alergeni recepta se ne cuvaju, nego racunaju iz namirnica, pa uvek prate izmene namirnica.
public final class AlergeniRecepta {

    public interface Namirnice {
        @Nullable
        Namirnica pronadji(String id);
    }

    private AlergeniRecepta() {
    }

    // Id-jevi alergena bez ponavljanja; null dok sve namirnice recepta nisu ucitane.
    @Nullable
    public static Set<String> izracunaj(@Nullable List<StavkaRecepta> sastojci, Namirnice namirnice) {
        Set<String> alergeni = new LinkedHashSet<>();
        if (sastojci == null) {
            return alergeni;
        }
        for (StavkaRecepta stavka : sastojci) {
            Namirnica namirnica = stavka.getNamirnicaId() == null ? null : namirnice.pronadji(stavka.getNamirnicaId());
            if (namirnica == null) {
                return null;
            }
            if (namirnica.getAlergenIds() != null) {
                alergeni.addAll(namirnica.getAlergenIds());
            }
        }
        return alergeni;
    }
}
