package rs.ac.uns.ftn.siit.recepti.domain;

import java.util.Locale;
import java.util.regex.Pattern;

// Korisnicko ime i email po istim pravilima kao RegistracijaZahtev na serveru (ISS).
// Lozinka po istoj politici kao u Firebase konzoli (najmanje 8 znakova i cifra), jer nju proverava i stranica za reset.
// Metode vracaju null kada je vrednost ispravna.
public final class ValidacijaNaloga {

    public static final int MIN_KORISNICKO_IME = 3;
    public static final int MAX_KORISNICKO_IME = 50;
    public static final int MAX_EMAIL = 255;
    public static final int MIN_LOZINKA = 8;
    // Najvise sto Firebase prima
    public static final int MAX_LOZINKA = 4096;
    public static final int MAX_BIOGRAFIJA = 1000;

    public enum Greska {
        OBAVEZNO,
        KORISNICKO_IME_DUZINA,
        KORISNICKO_IME_ZNAKOVI,
        EMAIL_NEISPRAVAN,
        LOZINKA_DUZINA,
        LOZINKA_BROJ,
        LOZINKE_SE_RAZLIKUJU,
        ISTA_LOZINKA
    }

    private static final Pattern ZNAKOVI_IMENA = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern BROJ = Pattern.compile(".*[0-9].*", Pattern.DOTALL);

    private ValidacijaNaloga() {
    }

    public static Greska proveriKorisnickoIme(String ime) {
        if (ime == null || ime.trim().isEmpty()) {
            return Greska.OBAVEZNO;
        }
        String vrednost = ime.trim();
        if (vrednost.length() < MIN_KORISNICKO_IME || vrednost.length() > MAX_KORISNICKO_IME) {
            return Greska.KORISNICKO_IME_DUZINA;
        }
        return ZNAKOVI_IMENA.matcher(vrednost).matches() ? null : Greska.KORISNICKO_IME_ZNAKOVI;
    }

    public static Greska proveriEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return Greska.OBAVEZNO;
        }
        String vrednost = email.trim();
        return vrednost.length() <= MAX_EMAIL && EMAIL.matcher(vrednost).matches()
                ? null : Greska.EMAIL_NEISPRAVAN;
    }

    public static Greska proveriLozinku(String lozinka) {
        if (lozinka == null || lozinka.isEmpty()) {
            return Greska.OBAVEZNO;
        }
        if (lozinka.length() < MIN_LOZINKA || lozinka.length() > MAX_LOZINKA) {
            return Greska.LOZINKA_DUZINA;
        }
        return BROJ.matcher(lozinka).matches() ? null : Greska.LOZINKA_BROJ;
    }

    public static Greska proveriNovuLozinku(String stara, String nova) {
        Greska greska = proveriLozinku(nova);
        if (greska != null) {
            return greska;
        }
        return nova.equals(stara) ? Greska.ISTA_LOZINKA : null;
    }

    public static Greska proveriPonovljenuLozinku(String lozinka, String ponovljena) {
        if (ponovljena == null || ponovljena.isEmpty()) {
            return Greska.OBAVEZNO;
        }
        return ponovljena.equals(lozinka) ? null : Greska.LOZINKE_SE_RAZLIKUJU;
    }

    // Korisnicko ime ne sme da sadrzi @, pa unos sa @ moze biti samo email.
    public static boolean jeEmail(String unos) {
        return unos.contains("@");
    }

    // Id dokumenta u korisnickaImena: "Marko" i "marko" su isto ime.
    public static String kljucImena(String ime) {
        return ime.trim().toLowerCase(Locale.ROOT);
    }
}
