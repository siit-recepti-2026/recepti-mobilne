package rs.ac.uns.ftn.siit.recepti.data.model;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

import java.io.Serializable;

// Jedan sastojak recepta, na primer 500 g brasna.
// Naziv je kopija iz namirnice, da lista ne bi trazila dodatne pozive.
// Da li je namirnica brendirana i njena boja citaju se iz NamirnicaRepository.
public class StavkaRecepta implements Serializable {

    private String namirnicaId;
    private String naziv;
    // null znaci da kolicina nije navedena, na primer "so po ukusu"
    private Double kolicina;
    private MernaJedinica mernaJedinica;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public StavkaRecepta() {
    }

    public StavkaRecepta(String namirnicaId, String naziv, Double kolicina, MernaJedinica mernaJedinica) {
        this.namirnicaId = namirnicaId;
        this.naziv = naziv;
        this.kolicina = kolicina;
        this.mernaJedinica = mernaJedinica;
    }

    public String getNamirnicaId() { return namirnicaId; }
    public void setNamirnicaId(String namirnicaId) { this.namirnicaId = namirnicaId; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public Double getKolicina() { return kolicina; }
    public void setKolicina(Double kolicina) { this.kolicina = kolicina; }

    public MernaJedinica getMernaJedinica() { return mernaJedinica; }
    public void setMernaJedinica(MernaJedinica mernaJedinica) { this.mernaJedinica = mernaJedinica; }
}
