package rs.ac.uns.ftn.siit.recepti.domain;

import java.util.Collections;
import java.util.List;

// Recept nije prosao ValidacijaRecepta; greske su u listi.
public class NeispravanReceptException extends Exception {

    private final List<GreskaRecepta> greske;

    public NeispravanReceptException(List<GreskaRecepta> greske) {
        super("Recept nije ispravan");
        this.greske = Collections.unmodifiableList(greske);
    }

    public List<GreskaRecepta> getGreske() {
        return greske;
    }
}
