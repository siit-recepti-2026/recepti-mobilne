package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;
import java.util.Date;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;

public class Notifikacija {
    @DocumentId
    private String id;
    private String naslov;
    private String tekst;
    private TipNotifikacije tip;
    private Date datum;
    private boolean procitana;
    private String link;

    public Notifikacija() { }

    public Notifikacija(String id, String naslov, String tekst, TipNotifikacije tip, Date datum, String link) {
        this.id = id;
        this.naslov = naslov;
        this.tekst = tekst;
        this.tip = tip;
        this.datum = datum;
        this.link = link;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNaslov() { return naslov; }
    public void setNaslov(String naslov) { this.naslov = naslov; }
    public String getTekst() { return tekst; }
    public void setTekst(String tekst) { this.tekst = tekst; }
    public TipNotifikacije getTip() { return tip; }
    public void setTip(TipNotifikacije tip) { this.tip = tip; }
    public Date getDatum() { return datum; }
    public void setDatum(Date datum) { this.datum = datum; }
    public boolean isProcitana() { return procitana; }
    public void setProcitana(boolean procitana) { this.procitana = procitana; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
}
