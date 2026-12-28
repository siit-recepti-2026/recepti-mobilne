package rs.ac.uns.ftn.siit.recepti.domain;

import androidx.annotation.Nullable;

// Prosecna ocena i broj ocena jednog recepta.
public final class ProsekOcena {

    private final double prosek;
    private final int broj;

    private ProsekOcena(double prosek, int broj) {
        this.prosek = prosek;
        this.broj = broj;
    }

    // Prosek posle nove ocene. staraOcena je null ako korisnik jos nije ocenio recept.
    public static ProsekOcena izracunaj(double prosek, int broj, @Nullable Integer staraOcena, int novaOcena) {
        // Ocene su celi brojevi, pa je i zbir ceo. Zaokruzivanje uklanja gresku decimalnog zapisa.
        long zbir = Math.round(prosek * broj);
        if (staraOcena == null) {
            return new ProsekOcena((double) (zbir + novaOcena) / (broj + 1), broj + 1);
        }
        return new ProsekOcena((double) (zbir - staraOcena + novaOcena) / broj, broj);
    }

    public double getProsek() { return prosek; }

    public int getBroj() { return broj; }
}