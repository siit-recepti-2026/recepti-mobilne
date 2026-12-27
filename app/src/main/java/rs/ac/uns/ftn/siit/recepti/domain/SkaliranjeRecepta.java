package rs.ac.uns.ftn.siit.recepti.domain;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Preracunavanje kolicina za drugi broj osoba (sekcija 4). Recept u bazi se ne menja:
// vraca se nova lista sastojaka. Koriste je detalji recepta, rezim kuvanja (#21)
// i dodavanje sastojaka na listu za kupovinu (11.1, Ilija).
public final class SkaliranjeRecepta {

    public static final int MIN_OSOBA = 1;
    public static final int MAX_OSOBA = 100;

    private SkaliranjeRecepta() {
    }

    // Sastojci bez kolicine ("so po ukusu") ostaju bez kolicine.
    // Ako je broj osoba isti kao u receptu, kolicine se ne zaokruzuju.
    public static List<StavkaRecepta> skaliraj(@Nullable List<StavkaRecepta> sastojci, int originalnoOsoba, int novoOsoba) {
        List<StavkaRecepta> rezultat = new ArrayList<>();
        if (sastojci == null) {
            return rezultat;
        }
        boolean isto = originalnoOsoba <= 0 || novoOsoba <= 0 || originalnoOsoba == novoOsoba;
        for (StavkaRecepta s : sastojci) {
            Double kolicina = s.getKolicina();
            if (kolicina != null && !isto) {
                kolicina = zaokruzi(kolicina * novoOsoba / originalnoOsoba, s.getMernaJedinica());
            }
            rezultat.add(new StavkaRecepta(s.getNamirnicaId(), s.getNaziv(), kolicina, s.getMernaJedinica()));
        }
        return rezultat;
    }

    // Zaokruzivanje prema jedinici, da kolicine budu upotrebljive u kuhinji:
    // g i ml: do 50 na ceo broj, do 500 na 5, preko toga na 10 (manje od 1 na desetinu)
    // kg i l: na desetinu; kasika, kasicica i solja: na cetvrtinu; komad i pakovanje: na pola.
    // Kolicina nikad ne pada na nulu, nego na najmanji korak.
    public static double zaokruzi(double kolicina, @Nullable MernaJedinica jedinica) {
        if (jedinica == null) {
            return naKorak(kolicina, 0.01);
        }
        switch (jedinica) {
            case GRAM:
            case MILILITAR:
                if (kolicina < 1) return naKorak(kolicina, 0.1);
                if (kolicina <= 50) return naKorak(kolicina, 1);
                if (kolicina <= 500) return naKorak(kolicina, 5);
                return naKorak(kolicina, 10);
            case KILOGRAM:
            case LITAR:
                return naKorak(kolicina, 0.1);
            case KASIKA:
            case KASICICA:
            case SOLJA:
                return naKorak(kolicina, 0.25);
            case KOMAD:
            case PAKOVANJE:
            default:
                return naKorak(kolicina, 0.5);
        }
    }

    private static double naKorak(double kolicina, double korak) {
        double zaokruzeno = Math.round(kolicina / korak) * korak;
        // Bez ostataka tipa 0.30000000000000004
        zaokruzeno = Math.round(zaokruzeno * 100) / 100.0;
        return Math.max(zaokruzeno, korak);
    }
}
