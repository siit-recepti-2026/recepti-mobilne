package rs.ac.uns.ftn.siit.recepti.data.model;

import java.util.List;

// Osnovne informacije o receptu za prikaz u listama (pretraga, pocetna, profil).
// Nije posebna kolekcija: pravi se od procitanog Recept-a.
// Alergeni se racunaju iz namirnicaIds i liste namirnica (NamirnicaRepository).
public class KarticaRecepta {

    private final String id;
    private final String naziv;
    private final String autorId;
    private final String autorKorisnickoIme;
    private final String tipJelaId;
    private final List<String> tipoviObrokaIds;
    private final List<String> tipoviIshraneIds;
    private final int brojPorcija;
    private final int ukupnoVremeMin;
    private final String glavnaSlikaId;
    private final List<String> namirnicaIds;
    private final double prosecnaOcena;
    private final int brojOcena;

    private KarticaRecepta(Recept recept) {
        this.id = recept.getId();
        this.naziv = recept.getNaziv();
        this.autorId = recept.getAutorId();
        this.autorKorisnickoIme = recept.getAutorKorisnickoIme();
        this.tipJelaId = recept.getTipJelaId();
        this.tipoviObrokaIds = recept.getTipoviObrokaIds();
        this.tipoviIshraneIds = recept.getTipoviIshraneIds();
        this.brojPorcija = recept.getBrojPorcija();
        this.ukupnoVremeMin = recept.getUkupnoVremeMin();
        this.glavnaSlikaId = recept.getGlavnaSlikaId();
        this.namirnicaIds = recept.getNamirnicaIds();
        this.prosecnaOcena = recept.getProsecnaOcena();
        this.brojOcena = recept.getBrojOcena();
    }

    public static KarticaRecepta od(Recept recept) {
        return new KarticaRecepta(recept);
    }

    public String getId() { return id; }
    public String getNaziv() { return naziv; }
    public String getAutorId() { return autorId; }
    public String getAutorKorisnickoIme() { return autorKorisnickoIme; }
    public String getTipJelaId() { return tipJelaId; }
    public List<String> getTipoviObrokaIds() { return tipoviObrokaIds; }
    public List<String> getTipoviIshraneIds() { return tipoviIshraneIds; }
    public int getBrojPorcija() { return brojPorcija; }
    public int getUkupnoVremeMin() { return ukupnoVremeMin; }
    public String getGlavnaSlikaId() { return glavnaSlikaId; }
    public List<String> getNamirnicaIds() { return namirnicaIds; }
    public double getProsecnaOcena() { return prosecnaOcena; }
    public int getBrojOcena() { return brojOcena; }
}
