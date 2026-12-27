package rs.ac.uns.ftn.siit.recepti.domain;

// Jedna greska pronadjena pri proveri recepta.
// indeks je redni broj sastojka ili koraka (od 0) na koji se greska odnosi, a -1 za ostala polja.
public class GreskaRecepta {

    public enum Vrsta {
        NAZIV_OBAVEZAN,
        NAZIV_PREDUGACAK,
        TIP_JELA_OBAVEZAN,
        TIP_OBROKA_OBAVEZAN,
        TIP_ISHRANE_OBAVEZAN,
        BROJ_PORCIJA_NEISPRAVAN,
        VREME_PRIPREME_NEISPRAVNO,
        GLAVNA_SLIKA_OBAVEZNA,
        PREVISE_DODATNIH_SLIKA,
        VIDEO_PREDUGACAK,
        VIDEO_NEISPRAVAN,
        PRICA_PREDUGACKA,
        OPIS_IZMENA_PREDUGACAK,
        SASTOJAK_OBAVEZAN,
        PREVISE_SASTOJAKA,
        NAMIRNICA_OBAVEZNA,
        KOLICINA_NEISPRAVNA,
        KOLICINA_OBAVEZNA,
        MERNA_JEDINICA_OBAVEZNA,
        KORAK_OBAVEZAN,
        PREVISE_KORAKA,
        NASLOV_KORAKA_PREDUGACAK,
        OPIS_KORAKA_OBAVEZAN,
        OPIS_KORAKA_PREDUGACAK,
        TIP_PRIPREME_OBAVEZAN,
        TRAJANJE_OBAVEZNO,
        TRAJANJE_NEISPRAVNO,
        PREVISE_SLIKA_KORAKA
    }

    private final Vrsta vrsta;
    private final int indeks;

    public GreskaRecepta(Vrsta vrsta) {
        this(vrsta, -1);
    }

    public GreskaRecepta(Vrsta vrsta, int indeks) {
        this.vrsta = vrsta;
        this.indeks = indeks;
    }

    public Vrsta getVrsta() { return vrsta; }
    public int getIndeks() { return indeks; }
}
