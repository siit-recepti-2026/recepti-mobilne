package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// Lista za kupovinu, zajedno sa svojim namirnicama.
public class ListaKupovine implements Serializable {

    @DocumentId
    private String id;
    private String naziv;
    private Date datumKreiranja;
    // Datum i vreme kupovine; null ako nije planirana
    private Date planiraniDatum;
    // Trajna lista se ne arhivira sama kada je sve kupljeno
    private boolean trajna;
    private boolean arhivirana;
    private List<StavkaKupovine> stavke = new ArrayList<>();
    private boolean obrisan;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public ListaKupovine() {
    }

    public int brojKupljenih() {
        int broj = 0;
        for (StavkaKupovine stavka : stavke) {
            if (stavka.isKupljeno()) {
                broj++;
            }
        }
        return broj;
    }

    // Kupovina je zavrsena kada je sve sa liste kupljeno. Prazna lista nije zavrsena.
    public boolean jeZavrsena() {
        return !stavke.isEmpty() && brojKupljenih() == stavke.size();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public Date getDatumKreiranja() { return datumKreiranja; }
    public void setDatumKreiranja(Date datumKreiranja) { this.datumKreiranja = datumKreiranja; }

    public Date getPlaniraniDatum() { return planiraniDatum; }
    public void setPlaniraniDatum(Date planiraniDatum) { this.planiraniDatum = planiraniDatum; }

    public boolean isTrajna() { return trajna; }
    public void setTrajna(boolean trajna) { this.trajna = trajna; }

    public boolean isArhivirana() { return arhivirana; }
    public void setArhivirana(boolean arhivirana) { this.arhivirana = arhivirana; }

    public List<StavkaKupovine> getStavke() { return stavke; }
    public void setStavke(List<StavkaKupovine> stavke) { this.stavke = stavke; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}