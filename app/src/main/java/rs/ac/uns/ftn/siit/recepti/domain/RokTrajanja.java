package rs.ac.uns.ftn.siit.recepti.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class RokTrajanja {
    public static final int DANA_PRE_ISTEKA = 7;
    private RokTrajanja() {
    }
    public static boolean jeIstekao(String rok, LocalDate danas) {
        return rok != null && LocalDate.parse(rok).isBefore(danas);
    }
    // Da li rok istice danas ili u narednih danaUnapred dana. Rok je oblika "2027-01-02".
    public static boolean uskoroIstice(String rok, LocalDate danas, int danaUnapred) {
        if (rok == null) {
            return false;
        }
        long preostaloDana = ChronoUnit.DAYS.between(danas, LocalDate.parse(rok));
        return preostaloDana >= 0 && preostaloDana <= danaUnapred;
    }
}