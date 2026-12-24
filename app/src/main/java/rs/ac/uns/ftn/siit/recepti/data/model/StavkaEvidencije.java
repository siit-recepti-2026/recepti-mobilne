package rs.ac.uns.ftn.siit.recepti.data.model;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import java.io.Serializable;
import com.google.firebase.firestore.DocumentId;

// Jedna namirnica iz evidencije korisnika. Obavezni su samo namirnicaId i naziv.
public class StavkaEvidencije implements Serializable {
    @DocumentId
    private String id;
    private String namirnicaId;
    private String naziv;
    private String brend;
    private Double kolicina;
    private MernaJedinica mernaJedinica;
    // Datum u obliku "2027-03-12"
    private String rokTrajanja;
    private String barkod;
    // Vreme poslednje izmene, u milisekundama
    private long izmenjeno;
    private boolean obrisan;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public StavkaEvidencije() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNamirnicaId() { return namirnicaId; }
    public void setNamirnicaId(String namirnicaId) { this.namirnicaId = namirnicaId; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public String getBrend() { return brend; }
    public void setBrend(String brend) { this.brend = brend; }

    public Double getKolicina() { return kolicina; }
    public void setKolicina(Double kolicina) { this.kolicina = kolicina; }

    public MernaJedinica getMernaJedinica() { return mernaJedinica; }
    public void setMernaJedinica(MernaJedinica mernaJedinica) { this.mernaJedinica = mernaJedinica; }

    public String getRokTrajanja() { return rokTrajanja; }
    public void setRokTrajanja(String rokTrajanja) { this.rokTrajanja = rokTrajanja; }

    public String getBarkod() { return barkod; }
    public void setBarkod(String barkod) { this.barkod = barkod; }

    public long getIzmenjeno() { return izmenjeno; }
    public void setIzmenjeno(long izmenjeno) { this.izmenjeno = izmenjeno; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}