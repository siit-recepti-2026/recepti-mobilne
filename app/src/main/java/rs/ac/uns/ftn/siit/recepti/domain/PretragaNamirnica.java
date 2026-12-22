package rs.ac.uns.ftn.siit.recepti.domain;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;

public final class PretragaNamirnica {

    private PretragaNamirnica() {
    }

    public static List<Namirnica> filtriraj(List<Namirnica> sve, String upit) {
        List<Namirnica> rezultat = new ArrayList<>();
        String trazeno = normalizuj(upit);
        for (Namirnica namirnica : sve) {
            if (namirnica.isObrisan()) {
                continue;
            }
            if (trazeno.isEmpty() || normalizuj(namirnica.getNaziv()).contains(trazeno)) {
                rezultat.add(namirnica);
            }
        }
        return rezultat;
    }

    static String normalizuj(String tekst) {
        if (tekst == null) {
            return "";
        }
        String bezKvacica = Normalizer.normalize(tekst.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return bezKvacica.replace("đ", "dj").replace("Đ", "Dj").toLowerCase(Locale.ROOT);
    }
}