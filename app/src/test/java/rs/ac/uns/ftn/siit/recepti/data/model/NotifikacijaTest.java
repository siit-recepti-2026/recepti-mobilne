package rs.ac.uns.ftn.siit.recepti.data.model;

import org.junit.Test;
import java.util.Date;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipNotifikacije;
import static org.junit.Assert.*;

public class NotifikacijaTest {
    @Test public void novaNotifikacijaJeNeprocitana() {
        Date vreme = new Date(123456L);
        Notifikacija n = new Notifikacija("n1", "Tajmer", "Vreme je isteklo",
                TipNotifikacije.ISTEK_TAJMERA, vreme, "recept/1");
        assertFalse(n.isProcitana());
        assertEquals(TipNotifikacije.ISTEK_TAJMERA, n.getTip());
        assertEquals(vreme, n.getDatum());
        assertEquals("recept/1", n.getLink());
        n.setProcitana(true);
        assertTrue(n.isProcitana());
    }
}
