package rs.ac.uns.ftn.siit.recepti.domain;

import java.io.Serializable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;

// Sta je korisnik izabrao u filterima. Prazan skup ili null znaci da se po tome ne filtrira.
public class FilterRecepata implements Serializable {

    private final Set<String> tipoviJela = new HashSet<>();
    private final Set<String> tipoviObroka = new HashSet<>();
    private final Set<String> tipoviIshrane = new HashSet<>();
    private final Set<TipPripreme> tipoviPripreme = EnumSet.noneOf(TipPripreme.class);
    // Alergeni koje recept ne sme da sadrzi
    private final Set<String> bezAlergena = new HashSet<>();
    private Integer najmanjeMinuta;
    private Integer najviseMinuta;

    public Set<String> getTipoviJela() { return tipoviJela; }
    public Set<String> getTipoviObroka() { return tipoviObroka; }
    public Set<String> getTipoviIshrane() { return tipoviIshrane; }
    public Set<TipPripreme> getTipoviPripreme() { return tipoviPripreme; }
    public Set<String> getBezAlergena() { return bezAlergena; }

    public Integer getNajmanjeMinuta() { return najmanjeMinuta; }
    public void setNajmanjeMinuta(Integer najmanjeMinuta) { this.najmanjeMinuta = najmanjeMinuta; }

    public Integer getNajviseMinuta() { return najviseMinuta; }
    public void setNajviseMinuta(Integer najviseMinuta) { this.najviseMinuta = najviseMinuta; }

    // Koliko je vrednosti izabrano, za broj na dugmetu "Filteri". Vreme se racuna kao jedna.
    public int brojIzabranih() {
        return tipoviJela.size() + tipoviObroka.size() + tipoviIshrane.size()
                + tipoviPripreme.size() + bezAlergena.size()
                + (najmanjeMinuta != null || najviseMinuta != null ? 1 : 0);
    }

    // Forma menja kopiju, da izbor ne bi vazio dok korisnik ne potvrdi.
    public FilterRecepata kopija() {
        FilterRecepata kopija = new FilterRecepata();
        kopija.tipoviJela.addAll(tipoviJela);
        kopija.tipoviObroka.addAll(tipoviObroka);
        kopija.tipoviIshrane.addAll(tipoviIshrane);
        kopija.tipoviPripreme.addAll(tipoviPripreme);
        kopija.bezAlergena.addAll(bezAlergena);
        kopija.najmanjeMinuta = najmanjeMinuta;
        kopija.najviseMinuta = najviseMinuta;
        return kopija;
    }
}