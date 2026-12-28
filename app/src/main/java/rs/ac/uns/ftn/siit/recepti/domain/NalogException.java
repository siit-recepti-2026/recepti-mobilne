package rs.ac.uns.ftn.siit.recepti.domain;

// Greska pri radu sa nalogom, prevedena iz Firebase izuzetaka u razlog koji ekran ume da prikaze.
public class NalogException extends Exception {

    public enum Razlog {
        KORISNICKO_IME_ZAUZETO,
        EMAIL_ZAUZET,
        EMAIL_NEISPRAVAN,
        SLABA_LOZINKA,
        POGRESNI_PODACI,
        POGRESNA_STARA_LOZINKA,
        EMAIL_NIJE_POTVRDJEN,
        NALOG_OBRISAN,
        REGISTRACIJA_NIJE_ZAVRSENA,
        PREVISE_POKUSAJA,
        NEMA_MREZE,
        NEPOZNATO
    }

    private final Razlog razlog;

    public NalogException(Razlog razlog) {
        super(razlog.name());
        this.razlog = razlog;
    }

    public NalogException(Razlog razlog, Throwable uzrok) {
        super(razlog.name(), uzrok);
        this.razlog = razlog;
    }

    public Razlog getRazlog() {
        return razlog;
    }
}
