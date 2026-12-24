package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;
import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaNamirnice;

public class Namirnica {
    @DocumentId
    private String id;
    private String naziv;
    private String kategorijaId;
    private MernaJedinica mernaJedinica;
    private VrstaNamirnice vrsta;
    private String brend;
    private String bojaTeksta;
    private String barkod;
    private boolean dozvoljenaBezKolicine;
    private List<String> alergenIds = new ArrayList<>();
    private boolean obrisan;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public Namirnica() {
    }

    public Namirnica(String id, String naziv, String kategorijaId, MernaJedinica mernaJedinica,
                     VrstaNamirnice vrsta, String brend, String bojaTeksta, String barkod,
                     boolean dozvoljenaBezKolicine, List<String> alergenIds) {
        this.id = id;
        this.naziv = naziv;
        this.kategorijaId = kategorijaId;
        this.mernaJedinica = mernaJedinica;
        this.vrsta = vrsta;
        this.brend = brend;
        this.bojaTeksta = bojaTeksta;
        this.barkod = barkod;
        this.dozvoljenaBezKolicine = dozvoljenaBezKolicine;
        this.alergenIds = alergenIds;
    }

    public boolean jeBrendirana() {
        return vrsta == VrstaNamirnice.BRENDIRANA;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public String getKategorijaId() { return kategorijaId; }
    public void setKategorijaId(String kategorijaId) { this.kategorijaId = kategorijaId; }

    public MernaJedinica getMernaJedinica() { return mernaJedinica; }
    public void setMernaJedinica(MernaJedinica mernaJedinica) { this.mernaJedinica = mernaJedinica; }

    public VrstaNamirnice getVrsta() { return vrsta; }
    public void setVrsta(VrstaNamirnice vrsta) { this.vrsta = vrsta; }

    public String getBrend() { return brend; }
    public void setBrend(String brend) { this.brend = brend; }

    public String getBojaTeksta() { return bojaTeksta; }
    public void setBojaTeksta(String bojaTeksta) { this.bojaTeksta = bojaTeksta; }

    public String getBarkod() { return barkod; }
    public void setBarkod(String barkod) { this.barkod = barkod; }

    public boolean isDozvoljenaBezKolicine() { return dozvoljenaBezKolicine; }
    public void setDozvoljenaBezKolicine(boolean dozvoljenaBezKolicine) { this.dozvoljenaBezKolicine = dozvoljenaBezKolicine; }

    public List<String> getAlergenIds() { return alergenIds; }
    public void setAlergenIds(List<String> alergenIds) { this.alergenIds = alergenIds; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }
}