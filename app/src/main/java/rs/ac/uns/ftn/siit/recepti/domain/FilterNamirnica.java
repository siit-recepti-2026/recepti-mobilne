package rs.ac.uns.ftn.siit.recepti.domain;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

// Pretraga po dostupnim namirnicama: odakle se uzimaju i koliko ih najvise sme da nedostaje.
public class FilterNamirnica implements Serializable {

    private static final int POCETNO_NEDOSTAJE = 2;

    private boolean izEvidencije;
    // Rucno izabrane namirnice; ne koriste se kada je izEvidencije ukljuceno
    private final Set<String> izabrane = new HashSet<>();
    private int najviseNedostaje = POCETNO_NEDOSTAJE;

    public boolean isIzEvidencije() { return izEvidencije; }
    public void setIzEvidencije(boolean izEvidencije) { this.izEvidencije = izEvidencije; }

    public Set<String> getIzabrane() { return izabrane; }

    public int getNajviseNedostaje() { return najviseNedostaje; }
    public void setNajviseNedostaje(int najviseNedostaje) { this.najviseNedostaje = najviseNedostaje; }

    // Prozor menja kopiju, da izbor ne bi vazio dok korisnik ne potvrdi.
    public FilterNamirnica kopija() {
        FilterNamirnica kopija = new FilterNamirnica();
        kopija.izEvidencije = izEvidencije;
        kopija.izabrane.addAll(izabrane);
        kopija.najviseNedostaje = najviseNedostaje;
        return kopija;
    }
}