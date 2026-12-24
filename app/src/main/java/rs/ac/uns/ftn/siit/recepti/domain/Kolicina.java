package rs.ac.uns.ftn.siit.recepti.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Unos i prikaz kolicine, na primer "1,5".
public final class Kolicina {

    private Kolicina() {
    }

    // Prazan unos znaci da kolicina nije navedena i vraca null.
    // Za neispravan unos baca NumberFormatException.
    public static Double procitaj(String unos) {
        String tekst = unos.trim().replace(',', '.');
        if (tekst.isEmpty()) {
            return null;
        }
        BigDecimal broj = new BigDecimal(tekst).setScale(3, RoundingMode.HALF_UP);
        if (broj.signum() <= 0) {
            throw new NumberFormatException("Kolicina mora biti veca od nule");
        }
        return broj.doubleValue();
    }

    // 1.0 prikazuje kao "1", a 1.5 kao "1,5".
    public static String prikazi(Double kolicina) {
        if (kolicina == null) {
            return "";
        }
        return BigDecimal.valueOf(kolicina)
                .setScale(3, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',');
    }
}