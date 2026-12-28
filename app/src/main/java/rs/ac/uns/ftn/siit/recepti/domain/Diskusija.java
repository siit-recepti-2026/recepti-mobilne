package rs.ac.uns.ftn.siit.recepti.domain;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;

// Od komentara iz baze pravi redove za prikaz: glavni komentar, pa ispod njega svi odgovori.
public final class Diskusija {

    private Diskusija() {
    }

    // Redosled vazi za glavne komentare. Odgovori idu od najstarijeg i vide se samo u otvorenim nizovima.
    public static List<StavkaDiskusije> slozi(List<Komentar> komentari, boolean najnovijiPrvo,
                                              Set<String> otvoreni) {
        List<Komentar> poDatumu = new ArrayList<>(komentari);
        poDatumu.sort(Comparator.comparing(Komentar::getDatum));
        Map<String, Komentar> poId = poId(komentari);

        List<Komentar> glavni = new ArrayList<>();
        Map<String, List<Komentar>> nizovi = new HashMap<>();
        Map<String, Integer> brojOdgovora = new HashMap<>();
        for (Komentar komentar : poDatumu) {
            List<Komentar> iznad = iznad(komentar, poId);
            if (iznad == null) {
                continue;
            }
            for (Komentar visi : iznad) {
                brojOdgovora.merge(visi.getId(), 1, Integer::sum);
            }
            if (iznad.isEmpty()) {
                glavni.add(komentar);
            } else {
                String glavniId = iznad.get(iznad.size() - 1).getId();
                nizovi.computeIfAbsent(glavniId, id -> new ArrayList<>()).add(komentar);
            }
        }
        if (najnovijiPrvo) {
            Collections.reverse(glavni);
        }

        List<StavkaDiskusije> stavke = new ArrayList<>();
        for (Komentar komentar : glavni) {
            boolean otvoren = otvoreni.contains(komentar.getId());
            stavke.add(new StavkaDiskusije(komentar, null, broj(brojOdgovora, komentar), otvoren));
            if (otvoren && nizovi.containsKey(komentar.getId())) {
                for (Komentar odgovor : nizovi.get(komentar.getId())) {
                    Komentar roditelj = poId.get(odgovor.getRoditeljId());
                    String kome = roditelj == komentar ? null : roditelj.getAutorKorisnickoIme();
                    stavke.add(new StavkaDiskusije(odgovor, kome, broj(brojOdgovora, odgovor), false));
                }
            }
        }
        return stavke;
    }

    // Id glavnog komentara u cijem se nizu nalazi zadati komentar; null ako je nesto iznad njega obrisano.
    @Nullable
    public static String glavniId(List<Komentar> komentari, String komentarId) {
        Map<String, Komentar> poId = poId(komentari);
        Komentar komentar = poId.get(komentarId);
        List<Komentar> iznad = komentar == null ? null : iznad(komentar, poId);
        if (iznad == null) {
            return null;
        }
        return iznad.isEmpty() ? komentarId : iznad.get(iznad.size() - 1).getId();
    }

    // Komentari iznad zadatog, od onog na koji je odgovoreno do glavnog.
    // Obrisani komentari se ne citaju iz baze, pa null znaci da je neki od njih obrisan
    // i da se ni ovaj ne prikazuje.
    @Nullable
    private static List<Komentar> iznad(Komentar komentar, Map<String, Komentar> poId) {
        List<Komentar> iznad = new ArrayList<>();
        String roditeljId = komentar.getRoditeljId();
        while (roditeljId != null) {
            Komentar roditelj = poId.get(roditeljId);
            if (roditelj == null) {
                return null;
            }
            iznad.add(roditelj);
            roditeljId = roditelj.getRoditeljId();
        }
        return iznad;
    }

    private static Map<String, Komentar> poId(List<Komentar> komentari) {
        Map<String, Komentar> poId = new HashMap<>();
        for (Komentar komentar : komentari) {
            poId.put(komentar.getId(), komentar);
        }
        return poId;
    }

    private static int broj(Map<String, Integer> brojOdgovora, Komentar komentar) {
        Integer broj = brojOdgovora.get(komentar.getId());
        return broj == null ? 0 : broj;
    }
}