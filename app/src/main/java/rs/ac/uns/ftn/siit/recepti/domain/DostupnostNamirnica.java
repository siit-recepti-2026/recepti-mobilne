package rs.ac.uns.ftn.siit.recepti.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;

// Sta korisnik moze da spremi od onoga sto ima (sekcija 6.1). Moze da se koristi i na pocetnoj strani.
// Gleda se samo da li namirnica postoji, a ne i kolicina, jer kolicina u evidenciji nije obavezna.
public final class DostupnostNamirnica {

    // Vodu svako ima, pa ne mora da se unosi u evidenciju
    private static final String VODA = "voda";

    private DostupnostNamirnica() {
    }

    // Namirnice kojima je istekao rok se ne racunaju.
    public static Set<String> izEvidencije(List<StavkaEvidencije> evidencija, LocalDate danas) {
        Set<String> dostupne = new HashSet<>();
        for (StavkaEvidencije stavka : evidencija) {
            if (!RokTrajanja.jeIstekao(stavka.getRokTrajanja(), danas)) {
                dostupne.add(stavka.getNamirnicaId());
            }
        }
        return dostupne;
    }

    // Recepti kojima ne nedostaje vise od dozvoljenog, uz nazive onoga sto nedostaje.
    // Prvi su oni kojima nedostaje najmanje.
    public static Map<Recept, List<String>> nadji(List<Recept> recepti, Set<String> dostupne,
                                                  int najviseNedostaje) {
        Map<Recept, List<String>> nedostaje = new LinkedHashMap<>();
        for (Recept recept : recepti) {
            nedostaje.put(recept, staNedostaje(recept, dostupne));
        }
        List<Recept> redosled = new ArrayList<>(recepti);
        redosled.sort(Comparator.comparingInt(recept -> nedostaje.get(recept).size()));

        Map<Recept, List<String>> rezultat = new LinkedHashMap<>();
        for (Recept recept : redosled) {
            if (nedostaje.get(recept).size() <= najviseNedostaje) {
                rezultat.put(recept, nedostaje.get(recept));
            }
        }
        return rezultat;
    }

    public static boolean nedostaje(String namirnicaId, Set<String> dostupne) {
        return !VODA.equals(namirnicaId) && !dostupne.contains(namirnicaId);
    }

    private static List<String> staNedostaje(Recept recept, Set<String> dostupne) {
        // Ista namirnica moze da bude u receptu dva puta, a broji se jednom
        Map<String, String> nedostaje = new LinkedHashMap<>();
        for (StavkaRecepta stavka : recept.getSastojci()) {
            String id = stavka.getNamirnicaId();
            if (nedostaje(id, dostupne)) {
                nedostaje.put(id, stavka.getNaziv());
            }
        }
        return new ArrayList<>(nedostaje.values());
    }
}