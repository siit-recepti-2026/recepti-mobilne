package rs.ac.uns.ftn.siit.recepti.domain;

import java.util.List;
import java.util.UUID;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;

// Dodavanje sastojaka recepta na listu za kupovinu (sekcija 11.1).
public final class DodavanjeNaListu {

    // Isto ogranicenje je i u pravilima u Firestore-u
    public static final int NAJVISE_STAVKI = 200;

    private DodavanjeNaListu() {
    }

    // Menja prosledjenu listu stavki. Namirnica koja je vec na listi dobija vecu kolicinu,
    // a ostale se dodaju na kraj.
    public static void dodaj(List<StavkaKupovine> stavke, List<StavkaRecepta> sastojci) {
        for (StavkaRecepta sastojak : sastojci) {
            if (!dodajNaPostojecu(stavke, sastojak)) {
                stavke.add(novaStavka(sastojak));
            }
        }
    }

    // Kupljene stavke se preskacu: ono sto je vec kupljeno ne pokriva novi recept.
    private static boolean dodajNaPostojecu(List<StavkaKupovine> stavke, StavkaRecepta sastojak) {
        for (StavkaKupovine stavka : stavke) {
            if (!stavka.isKupljeno()
                    && sastojak.getNamirnicaId().equals(stavka.getNamirnicaId())
                    && saberi(stavka, sastojak)) {
                return true;
            }
        }
        return false;
    }

    // Vraca false ako jedinice ne mogu da se saberu, na primer komad i gram.
    private static boolean saberi(StavkaKupovine stavka, StavkaRecepta sastojak) {
        if (sastojak.getKolicina() == null) {
            // "So po ukusu": dovoljno je sto je vec na listi
            return true;
        }
        if (stavka.getKolicina() == null) {
            stavka.setKolicina(sastojak.getKolicina());
            stavka.setMernaJedinica(sastojak.getMernaJedinica());
            return true;
        }
        Double dodatak = PretvaranjeJedinica.pretvori(sastojak.getKolicina(),
                sastojak.getMernaJedinica(), stavka.getMernaJedinica());
        if (dodatak == null) {
            return false;
        }
        stavka.setKolicina(PretvaranjeJedinica.zaokruzi(stavka.getKolicina() + dodatak));
        return true;
    }

    private static StavkaKupovine novaStavka(StavkaRecepta sastojak) {
        StavkaKupovine stavka = new StavkaKupovine();
        stavka.setId(UUID.randomUUID().toString());
        stavka.setNamirnicaId(sastojak.getNamirnicaId());
        stavka.setNaziv(sastojak.getNaziv());
        stavka.setKolicina(sastojak.getKolicina());
        stavka.setMernaJedinica(sastojak.getMernaJedinica());
        return stavka;
    }
}