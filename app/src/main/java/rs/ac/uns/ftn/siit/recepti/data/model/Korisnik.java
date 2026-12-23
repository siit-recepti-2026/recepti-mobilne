package rs.ac.uns.ftn.siit.recepti.data.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.Uloga;

// Profil iz korisnici/{uid}. Id dokumenta je uid iz Firebase Authentication.
public class Korisnik {

    @DocumentId
    private String id;
    private String korisnickoIme;
    private String email;
    private Uloga uloga;
    private String slikaId;
    private Lokacija region;
    private String biografija;
    private int brojRecepata;
    private boolean obrisan;

    public Korisnik() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getKorisnickoIme() { return korisnickoIme; }
    public void setKorisnickoIme(String korisnickoIme) { this.korisnickoIme = korisnickoIme; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Uloga getUloga() { return uloga; }
    public void setUloga(Uloga uloga) { this.uloga = uloga; }

    public String getSlikaId() { return slikaId; }
    public void setSlikaId(String slikaId) { this.slikaId = slikaId; }

    public Lokacija getRegion() { return region; }
    public void setRegion(Lokacija region) { this.region = region; }

    public String getBiografija() { return biografija; }
    public void setBiografija(String biografija) { this.biografija = biografija; }

    public int getBrojRecepata() { return brojRecepata; }
    public void setBrojRecepata(int brojRecepata) { this.brojRecepata = brojRecepata; }

    public boolean isObrisan() { return obrisan; }
    public void setObrisan(boolean obrisan) { this.obrisan = obrisan; }

    @Exclude
    public boolean jeAdministrator() {
        return uloga == Uloga.ADMINISTRATOR;
    }
}
