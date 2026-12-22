package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.List;

// Dokument recepti/{id}, polja prema modelu iz zajednickog tehnickog dela.
// Sastojci i koraci stoje unutar recepta, pa se ceo recept cita jednim pozivom.
// Alergeni se ne cuvaju: racunaju se iz namirnica recepta.
public class Recept {

    // Id dokumenta; Firestore ga sam popuni pri citanju i ne upisuje ga kao polje
    @DocumentId
    private String id;

    private String naziv;
    private String autorId;
    // Kopija korisnickog imena autora; ne zastareva jer se korisnicko ime ne menja
    private String autorKorisnickoIme;
    private String tipJelaId;
    private List<String> tipoviObrokaIds = new ArrayList<>();
    private List<String> tipoviIshraneIds = new ArrayList<>();
    private int brojPorcija;
    private int ukupnoVremeMin;
    private String glavnaSlikaId;
    private List<String> dodatneSlikeIds = new ArrayList<>();
    private String video;
    private Lokacija poreklo;
    // Kopija regiona autora u trenutku objave; kasnija promena regiona ga ne menja
    private Lokacija regionAutora;
    private String prica;
    private List<StavkaRecepta> sastojci = new ArrayList<>();
    // Id-jevi namirnica iz sastojaka, za pretragu po namirnicama
    private List<String> namirnicaIds = new ArrayList<>();
    private List<KorakPripreme> koraci = new ArrayList<>();
    // Popunjeno samo kod modifikacije postojeceg recepta (sekcija 5)
    private String originalId;
    private String opisIzmena;
    private double prosecnaOcena;
    private int brojOcena;
    // Vreme servera u trenutku upisa
    @ServerTimestamp
    private Timestamp datumKreiranja;
    private boolean obrisan;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public Recept() {
    }

    public boolean jeModifikacija() {
        return originalId != null;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public String getAutorId() { return autorId; }
    public void setAutorId(String autorId) { this.autorId = autorId; }

    public String getAutorKorisnickoIme() { return autorKorisnickoIme; }
    public void setAutorKorisnickoIme(String autorKorisnickoIme) { this.autorKorisnickoIme = autorKorisnickoIme; }

    public String getTipJelaId() { return tipJelaId; }
    public void setTipJelaId(String tipJelaId) { this.tipJelaId = tipJelaId; }

    public List<String> getTipoviObrokaIds() { return tipoviObrokaIds; }
    public void setTipoviObrokaIds(List<String> tipoviObrokaIds) { this.tipoviObrokaIds = tipoviObrokaIds; }

    public List<String> getTipoviIshraneIds() { return tipoviIshraneIds; }
    public void setTipoviIshraneIds(List<String> tipoviIshraneIds) { this.tipoviIshraneIds = tipoviIshraneIds; }

    public int getBrojPorcija() { return brojPorcija; }
    public void setBrojPorcija(int brojPorcija) { this.brojPorcija = brojPorcija; }

    public int getUkupnoVremeMin() { return ukupnoVremeMin; }
    public void setUkupnoVremeMin(int ukupnoVremeMin) { this.ukupnoVremeMin = ukupnoVremeMin; }

    public String getGlavnaSlikaId() { return glavnaSlikaId; }
    public void setGlavnaSlikaId(String glavnaSlikaId) { this.glavnaSlikaId = glavnaSlikaId; }

    public List<String> getDodatneSlikeIds() { return dodatneSlikeIds; }
    public void setDodatneSlikeIds(List<String> dodatneSlikeIds) { this.dodatneSlikeIds = dodatneSlikeIds; }

    public String getVideo() { return video; }
    public void setVideo(String video) { this.video = video; }

    public Lokacija getPoreklo() { return poreklo; }
    public void setPoreklo(Lokacija poreklo) { this.poreklo = poreklo; }

    public Lokacija getRegionAutora() { return regionAutora; }
    public void setRegionAutora(Lokacija regionAutora) { this.regionAutora = regionAutora; }

    public String getPrica() { return prica; }
    public void setPrica(String prica) { this.prica = prica; }

    public List<StavkaRecepta> getSastojci() { return sastojci; }
    public void setSastojci(List<StavkaRecepta> sastojci) { this.sastojci = sastojci; }

    public List<String> getNamirnicaIds() { return namirnicaIds; }
    public void setNamirnicaIds(List<String> namirnicaIds) { this.namirnicaIds = namirnicaIds; }

    public List<KorakPripreme> getKoraci() { return koraci; }
    public void setKoraci(List<KorakPripreme> koraci) { this.koraci = koraci; }

    public String getOriginalId() { return originalId; }
    public void setOriginalId(String originalId) { this.originalId = originalId; }

    public String getOpisIzmena() { return opisIzmena; }
    public void setOpisIzmena(String opisIzmena) { this.opisIzmena = opisIzmena; }

    public double getProsecnaOcena() { return prosecnaOcena; }
    public void setProsecnaOcena(double prosecnaOcena) { this.prosecnaOcena = prosecnaOcena; }

    public int getBrojOcena() { return brojOcena; }
    public void setBrojOcena(int brojOcena) { this.brojOcena = brojOcena; }

    public Timestamp getDatumKreiranja() { return datumKreiranja; }
    public void setDatumKreiranja(Timestamp datumKreiranja) { this.datumKreiranja = datumKreiranja; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}
