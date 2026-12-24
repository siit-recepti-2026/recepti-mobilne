package rs.ac.uns.ftn.siit.recepti.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

public final class Datumi {

    private static final DateTimeFormatter PRIKAZ = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter PRIKAZ_SA_VREMENOM =
            DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private Datumi() {
    }

    // "2027-01-02" prikazuje kao "02.01.2027."
    public static String prikazi(String datum) {
        return datum == null ? "" : LocalDate.parse(datum).format(PRIKAZ);
    }

    // Datum i vreme po satu telefona, na primer "02.01.2027. 17:30"
    public static String prikaziSaVremenom(Date datum) {
        return datum == null ? "" : uLokalno(datum).format(PRIKAZ_SA_VREMENOM);
    }

    public static LocalDateTime uLokalno(Date datum) {
        return LocalDateTime.ofInstant(datum.toInstant(), ZoneId.systemDefault());
    }

    public static Date uDatum(LocalDateTime lokalno) {
        return Date.from(lokalno.atZone(ZoneId.systemDefault()).toInstant());
    }
}