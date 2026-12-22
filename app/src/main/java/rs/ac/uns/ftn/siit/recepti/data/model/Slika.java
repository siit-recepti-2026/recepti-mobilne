package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

// Dokument slike/{id}: JPEG kao Base64 tekst, jer Firebase Storage nije dostupan na Spark planu.
public class Slika {

    private String podaci;
    private String vlasnikId;
    private int sirina;
    private int visina;
    @ServerTimestamp
    private Timestamp datum;

    public Slika() {
    }

    public Slika(String podaci, String vlasnikId, int sirina, int visina) {
        this.podaci = podaci;
        this.vlasnikId = vlasnikId;
        this.sirina = sirina;
        this.visina = visina;
    }

    public String getPodaci() { return podaci; }
    public void setPodaci(String podaci) { this.podaci = podaci; }

    public String getVlasnikId() { return vlasnikId; }
    public void setVlasnikId(String vlasnikId) { this.vlasnikId = vlasnikId; }

    public int getSirina() { return sirina; }
    public void setSirina(int sirina) { this.sirina = sirina; }

    public int getVisina() { return visina; }
    public void setVisina(int visina) { this.visina = visina; }

    public Timestamp getDatum() { return datum; }
    public void setDatum(Timestamp datum) { this.datum = datum; }
}
