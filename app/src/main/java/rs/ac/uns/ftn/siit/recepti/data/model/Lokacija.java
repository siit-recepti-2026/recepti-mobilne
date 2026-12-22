package rs.ac.uns.ftn.siit.recepti.data.model;

// Lokacija kao na ISS-u: drzava, region i/ili grad, uz koordinate za mapu.
// Koristi se za poreklo recepta i za region autora.
public class Lokacija {

    private String drzava;
    private String region;
    private String grad;
    private Double lat;
    private Double lng;

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public Lokacija() {
    }

    public Lokacija(String drzava, String region, String grad, Double lat, Double lng) {
        this.drzava = drzava;
        this.region = region;
        this.grad = grad;
        this.lat = lat;
        this.lng = lng;
    }

    public String getDrzava() { return drzava; }
    public void setDrzava(String drzava) { this.drzava = drzava; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getGrad() { return grad; }
    public void setGrad(String grad) { this.grad = grad; }

    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }

    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
}
