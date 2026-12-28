package rs.ac.uns.ftn.siit.recepti.data.model;

import java.util.Date;

// Jedna ocena recepta, bez podatka o tome ko ju je dao.
public class Ocena {

    private final String receptId;
    private final int ocena;
    private final Date datum;

    public Ocena(String receptId, int ocena, Date datum) {
        this.receptId = receptId;
        this.ocena = ocena;
        this.datum = datum;
    }

    public String getReceptId() { return receptId; }

    public int getOcena() { return ocena; }

    public Date getDatum() { return datum; }
}