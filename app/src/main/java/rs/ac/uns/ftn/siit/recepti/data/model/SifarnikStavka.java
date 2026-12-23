package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;

public class SifarnikStavka {
    @DocumentId
    private String id;
    private String naziv;
    private String opis;
    private boolean obrisan;

    public SifarnikStavka() { }

    public SifarnikStavka(String id, String naziv, String opis, boolean obrisan) {
        this.id = id;
        this.naziv = naziv;
        this.opis = opis;
        this.obrisan = obrisan;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }
    public String getOpis() { return opis; }
    public void setOpis(String opis) { this.opis = opis; }
    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}
