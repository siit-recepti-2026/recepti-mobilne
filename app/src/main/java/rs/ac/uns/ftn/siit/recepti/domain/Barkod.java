package rs.ac.uns.ftn.siit.recepti.domain;

public final class Barkod {

    private Barkod() {
    }

    // Poslednja cifra bar-koda je kontrolna: racuna se iz ostalih i otkriva gresku u kucanju.
    // Cifre se sabiraju zdesna, naizmenicno puta 1 i puta 3, i zbir mora da bude deljiv sa 10.
    public static boolean ispravan(String barkod) {
        if (!barkod.matches("\\d{8}|\\d{12,14}")) {
            return false;
        }
        int zbir = 0;
        for (int i = 0; i < barkod.length(); i++) {
            int cifra = barkod.charAt(barkod.length() - 1 - i) - '0';
            zbir += i % 2 == 0 ? cifra : 3 * cifra;
        }
        return zbir % 10 == 0;
    }
}