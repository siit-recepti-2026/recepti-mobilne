package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// Komentar na recept ili odgovor na drugi komentar.
public class Komentar {

    @DocumentId
    private String id;
    private String tekst;
    private String autorId;
    private String autorKorisnickoIme;
    // Id-jevi slika uz komentar; same slike su u kolekciji slike
    private List<String> slikeIds = new ArrayList<>();
    // Vreme upisuje server, da ne zavisi od sata na telefonu
    @ServerTimestamp
    private Date datum;
    // Komentar na koji je ovo odgovor; null ako je komentar na sam recept
    private String roditeljId;
    private boolean izmenjen;
    private boolean obrisan;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public Komentar() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTekst() { return tekst; }
    public void setTekst(String tekst) { this.tekst = tekst; }

    public String getAutorId() { return autorId; }
    public void setAutorId(String autorId) { this.autorId = autorId; }

    public String getAutorKorisnickoIme() { return autorKorisnickoIme; }
    public void setAutorKorisnickoIme(String autorKorisnickoIme) { this.autorKorisnickoIme = autorKorisnickoIme; }

    public List<String> getSlikeIds() { return slikeIds; }
    public void setSlikeIds(List<String> slikeIds) { this.slikeIds = slikeIds; }

    public Date getDatum() { return datum; }
    public void setDatum(Date datum) { this.datum = datum; }

    public String getRoditeljId() { return roditeljId; }
    public void setRoditeljId(String roditeljId) { this.roditeljId = roditeljId; }

    public boolean isIzmenjen() { return izmenjen; }
    public void setIzmenjen(boolean izmenjen) { this.izmenjen = izmenjen; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}