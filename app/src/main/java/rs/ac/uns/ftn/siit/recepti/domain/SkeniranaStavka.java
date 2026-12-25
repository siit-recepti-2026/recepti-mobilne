package rs.ac.uns.ftn.siit.recepti.domain;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Racunanje kolicine za proizvode dodate skeniranjem.
public final class SkeniranaStavka {

    // Najveca kolicina koju dozvoljavaju i forma i pravila u Firestore-u
    private static final double NAJVECA_KOLICINA = 9_999_999_999d;

    private SkeniranaStavka() {
    }

    // Kolicina jednog pakovanja postaje ukupna: 2 komada od 1,5 l su 3 l.
    // Ako kolicina pakovanja nije poznata, pamti se samo broj komada.
    public static void pomnozi(StavkaEvidencije stavka, int komada) {
        if (stavka.getKolicina() == null) {
            stavka.setKolicina((double) komada);
            stavka.setMernaJedinica(MernaJedinica.KOMAD);
        } else {
            stavka.setKolicina(ograniceno(stavka.getKolicina() * komada));
        }
    }

    // Dodaje novu kolicinu na postojecu stavku sa istim bar-kodom.
    // Vraca false i nista ne menja ako jedinice ne mogu da se saberu.
    public static boolean dodaj(StavkaEvidencije postojeca, StavkaEvidencije nova) {
        if (postojeca.getKolicina() == null) {
            postojeca.setKolicina(nova.getKolicina());
            postojeca.setMernaJedinica(nova.getMernaJedinica());
        } else {
            Double dodatak = PretvaranjeJedinica.pretvori(nova.getKolicina(),
                    nova.getMernaJedinica(), postojeca.getMernaJedinica());
            if (dodatak == null) {
                return false;
            }
            postojeca.setKolicina(ograniceno(postojeca.getKolicina() + dodatak));
        }
        postojeca.setRokTrajanja(raniji(postojeca.getRokTrajanja(), nova.getRokTrajanja()));
        return true;
    }

    // Rokovi su oblika "2027-01-02", pa je raniji onaj koji je manji i kao tekst.
    private static String raniji(String prvi, String drugi) {
        if (prvi == null || drugi == null) {
            return prvi == null ? drugi : prvi;
        }
        return prvi.compareTo(drugi) <= 0 ? prvi : drugi;
    }

    private static double ograniceno(double kolicina) {
        return Math.min(PretvaranjeJedinica.zaokruzi(kolicina), NAJVECA_KOLICINA);
    }
}