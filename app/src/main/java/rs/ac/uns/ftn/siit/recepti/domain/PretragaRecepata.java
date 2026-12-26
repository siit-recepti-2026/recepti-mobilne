package rs.ac.uns.ftn.siit.recepti.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.KorakPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;

// Pretraga po nazivu i filteri (sekcija 6).
// Unutar jedne grupe dovoljna je jedna izabrana vrednost, a sve grupe moraju da budu zadovoljene:
// (supa ili corba) i rucak i do 30 minuta.
public final class PretragaRecepata {

    private PretragaRecepata() {
    }

    public static List<Recept> filtriraj(List<Recept> recepti, String upit, FilterRecepata filter,
                                         AlergeniRecepta.Namirnice namirnice) {
        List<Recept> rezultat = new ArrayList<>();
        for (Recept recept : recepti) {
            if (odgovaraNaziv(recept.getNaziv(), upit)
                    && odgovara(filter.getTipoviJela(), Collections.singleton(recept.getTipJelaId()))
                    && odgovara(filter.getTipoviObroka(), recept.getTipoviObrokaIds())
                    && odgovara(filter.getTipoviIshrane(), recept.getTipoviIshraneIds())
                    && odgovara(filter.getTipoviPripreme(), tipoviPripreme(recept))
                    && odgovaraVreme(recept.getUkupnoVremeMin(), filter)
                    && bezAlergena(recept, filter.getBezAlergena(), namirnice)) {
                rezultat.add(recept);
            }
        }
        return rezultat;
    }

    // Naziv mora da sadrzi svaku upisanu rec, bez obzira na velika slova, kvacice i redosled.
    private static boolean odgovaraNaziv(String naziv, String upit) {
        String gdeSeTrazi = PretragaNamirnica.normalizuj(naziv);
        for (String rec : PretragaNamirnica.normalizuj(upit).split("\\s+")) {
            if (!gdeSeTrazi.contains(rec)) {
                return false;
            }
        }
        return true;
    }

    private static <T> boolean odgovara(Set<T> izabrano, Collection<T> uReceptu) {
        return izabrano.isEmpty()
                || (uReceptu != null && !Collections.disjoint(izabrano, uReceptu));
    }

    // Tip pripreme stoji na koracima, pa recept moze da ih ima vise.
    private static Set<TipPripreme> tipoviPripreme(Recept recept) {
        Set<TipPripreme> tipovi = new HashSet<>();
        if (recept.getKoraci() != null) {
            for (KorakPripreme korak : recept.getKoraci()) {
                tipovi.add(korak.getTipPripreme());
            }
        }
        return tipovi;
    }

    private static boolean odgovaraVreme(int minuta, FilterRecepata filter) {
        return (filter.getNajmanjeMinuta() == null || minuta >= filter.getNajmanjeMinuta())
                && (filter.getNajviseMinuta() == null || minuta <= filter.getNajviseMinuta());
    }

    // Ako za neku namirnicu jos ne znamo alergene, recept se ne prikazuje: bolje sakriti
    // bezbedan recept nego prikazati onaj koji korisniku moze da skodi.
    private static boolean bezAlergena(Recept recept, Set<String> alergeni,
                                       AlergeniRecepta.Namirnice namirnice) {
        if (alergeni.isEmpty()) {
            return true;
        }
        Set<String> uReceptu = AlergeniRecepta.izracunaj(recept.getSastojci(), namirnice);
        return uReceptu != null && Collections.disjoint(alergeni, uReceptu);
    }
}