package rs.ac.uns.ftn.siit.recepti.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class Datumi {

    private static final DateTimeFormatter PRIKAZ = DateTimeFormatter.ofPattern("dd.MM.yyyy.");

    private Datumi() {
    }

    // "2027-01-02" prikazuje kao "02.01.2027."
    public static String prikazi(String datum) {
        return datum == null ? "" : LocalDate.parse(datum).format(PRIKAZ);
    }
}