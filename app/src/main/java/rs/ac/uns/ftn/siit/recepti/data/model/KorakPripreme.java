package rs.ac.uns.ftn.siit.recepti.data.model;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;

// Jedan korak pripreme. Redosled koraka je redosled u listi recepta.
public class KorakPripreme {

    private String naslov;
    private String opis;
    private TipPripreme tipPripreme;
    // null kada trajanje nije navedeno (dozvoljeno samo za BEZ_TERMICKE_OBRADE i OSTALO)
    private Integer trajanjeMin;
    private List<String> slikeIds = new ArrayList<>();

    // Prazan konstruktor je potreban da bi Firestore sam pretvorio dokument u objekat
    public KorakPripreme() {
    }

    public KorakPripreme(String naslov, String opis, TipPripreme tipPripreme, Integer trajanjeMin,
                         List<String> slikeIds) {
        this.naslov = naslov;
        this.opis = opis;
        this.tipPripreme = tipPripreme;
        this.trajanjeMin = trajanjeMin;
        this.slikeIds = slikeIds;
    }

    public String getNaslov() { return naslov; }
    public void setNaslov(String naslov) { this.naslov = naslov; }

    public String getOpis() { return opis; }
    public void setOpis(String opis) { this.opis = opis; }

    public TipPripreme getTipPripreme() { return tipPripreme; }
    public void setTipPripreme(TipPripreme tipPripreme) { this.tipPripreme = tipPripreme; }

    public Integer getTrajanjeMin() { return trajanjeMin; }
    public void setTrajanjeMin(Integer trajanjeMin) { this.trajanjeMin = trajanjeMin; }

    public List<String> getSlikeIds() { return slikeIds; }
    public void setSlikeIds(List<String> slikeIds) { this.slikeIds = slikeIds; }
}
