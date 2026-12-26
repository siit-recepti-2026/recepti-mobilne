package rs.ac.uns.ftn.siit.recepti.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Pretvaranje grama u kilograme i mililitara u litre, i obrnuto.
public final class PretvaranjeJedinica {

    private PretvaranjeJedinica() {
    }

    // Vraca null ako jedinice ne mogu da se porede, na primer litar i komad.
    public static Double pretvori(double kolicina, MernaJedinica iz, MernaJedinica u) {
        if (iz == u) {
            return kolicina;
        }
        if (osnovna(iz) == null || osnovna(iz) != osnovna(u)) {
            return null;
        }
        return zaokruzi(kolicina * uOsnovnoj(iz) / uOsnovnoj(u));
    }

    static double zaokruzi(double kolicina) {
        return BigDecimal.valueOf(kolicina).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }

    private static MernaJedinica osnovna(MernaJedinica jedinica) {
        switch (jedinica) {
            case GRAM:
            case KILOGRAM:
                return MernaJedinica.GRAM;
            case MILILITAR:
            case LITAR:
                return MernaJedinica.MILILITAR;
            default:
                return null;
        }
    }

    private static double uOsnovnoj(MernaJedinica jedinica) {
        return jedinica == MernaJedinica.KILOGRAM || jedinica == MernaJedinica.LITAR ? 1000 : 1;
    }
}