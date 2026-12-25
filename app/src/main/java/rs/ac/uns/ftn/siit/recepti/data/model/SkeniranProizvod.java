package rs.ac.uns.ftn.siit.recepti.data.model;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Ono sto znamo o proizvodu posle skeniranja. Bar-kod je uvek poznat, a ostalo ne mora da bude.
public class SkeniranProizvod {

    public enum Ishod { PRONADJEN, NIJE_PRONADJEN, GRESKA }

    private final String barkod;
    private final Ishod ishod;
    private String naziv;
    private String brend;
    private Double kolicina;
    private MernaJedinica mernaJedinica;

    public SkeniranProizvod(String barkod, Ishod ishod) {
        this.barkod = barkod;
        this.ishod = ishod;
    }

    public String getBarkod() { return barkod; }

    public Ishod getIshod() { return ishod; }

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { this.naziv = naziv; }

    public String getBrend() { return brend; }
    public void setBrend(String brend) { this.brend = brend; }

    public Double getKolicina() { return kolicina; }
    public MernaJedinica getMernaJedinica() { return mernaJedinica; }

    public void setPakovanje(Double kolicina, MernaJedinica mernaJedinica) {
        this.kolicina = kolicina;
        this.mernaJedinica = mernaJedinica;
    }
}