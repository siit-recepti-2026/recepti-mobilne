package rs.ac.uns.ftn.siit.recepti.util;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

// Geocoder za Srbiju vraca imena na cirilici cak i kad se trazi latinica, a aplikacija je na latinici.
public final class Latinica {

    private static final String CIRILICA = "АБВГДЂЕЖЗИЈКЛЉМНЊОПРСТЋУФХЦЧЏШ";
    private static final String[] LATINICA = {"A", "B", "V", "G", "D", "Đ", "E", "Ž", "Z", "I", "J", "K",
            "L", "Lj", "M", "N", "Nj", "O", "P", "R", "S", "T", "Ć", "U", "F", "H", "C", "Č", "Dž", "Š"};
    private static final Map<Character, String> SLOVA = new HashMap<>();

    static {
        for (int i = 0; i < CIRILICA.length(); i++) {
            char veliko = CIRILICA.charAt(i);
            SLOVA.put(veliko, LATINICA[i]);
            SLOVA.put(Character.toLowerCase(veliko), LATINICA[i].toLowerCase());
        }
    }

    private Latinica() {
    }

    @Nullable
    public static String uLatinicu(@Nullable String tekst) {
        if (tekst == null) {
            return null;
        }
        StringBuilder rezultat = new StringBuilder(tekst.length());
        for (int i = 0; i < tekst.length(); i++) {
            char c = tekst.charAt(i);
            String zamena = SLOVA.get(c);
            if (zamena == null) {
                rezultat.append(c);
            } else if (zamena.length() == 2 && Character.isUpperCase(c) && sledeceVeliko(tekst, i)) {
                // "ЉУБИЦА" -> "LJUBICA", a "Љубица" -> "Ljubica"
                rezultat.append(zamena.toUpperCase());
            } else {
                rezultat.append(zamena);
            }
        }
        return rezultat.toString();
    }

    private static boolean sledeceVeliko(String tekst, int i) {
        return i + 1 < tekst.length() && Character.isUpperCase(tekst.charAt(i + 1));
    }
}
