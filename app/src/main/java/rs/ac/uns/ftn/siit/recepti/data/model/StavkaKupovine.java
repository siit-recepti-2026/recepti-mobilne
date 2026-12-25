package rs.ac.uns.ftn.siit.recepti.data.model;

import java.io.Serializable;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Jedna namirnica na listi za kupovinu. Cuva se unutar dokumenta liste.
public class StavkaKupovine implements Serializable {
    private String id;
    private String namirnicaId;
    private String naziv;
    private Double kolicina;
    private MernaJedinica mernaJedinica;
    private boolean kupljeno;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio podatke u objekat
    public StavkaKupovine() {
    }

    public StavkaKupovine kopija() {
        StavkaKupovine kopija = new StavkaKupovine();
        kopija.id = id;
        kopija.namirnicaId = namirnicaId;
        kopija.naziv = naziv;
        kopija.kolicina = kolicina;
        kopija.mernaJedinica = mernaJedinica;
        kopija.kupljeno = kupljeno;
        return kopija;
    }

    public String getId() { return id; }

    public void setId(String id) { this.id = id; }
    public String getNamirnicaId() { return namirnicaId; }
    public void setNamirnicaId(String namirnicaId) { this.namirnicaId = namirnicaId; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public Double getKolicina() { return kolicina; }
    public void setKolicina(Double kolicina) { this.kolicina = kolicina; }

    public MernaJedinica getMernaJedinica() { return mernaJedinica; }
    public void setMernaJedinica(MernaJedinica mernaJedinica) { this.mernaJedinica = mernaJedinica; }

    public boolean isKupljeno() { return kupljeno; }
    public void setKupljeno(boolean kupljeno) { this.kupljeno = kupljeno; }
}