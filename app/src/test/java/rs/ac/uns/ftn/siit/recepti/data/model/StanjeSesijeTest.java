package rs.ac.uns.ftn.siit.recepti.data.model;

import org.junit.Test;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.Uloga;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StanjeSesijeTest {
    @Test
    public void drugiNalogNeNasledjujeSacuvanuSesiju() {
        StanjeSesije stanje = StanjeSesije.izSacuvanihPodataka("novi", "stari", "ADMINISTRATOR");
        assertFalse(stanje.jePrijavljen());
        assertFalse(stanje.jeAdmin());
        assertNull(stanje.getKorisnikId());
    }

    @Test
    public void sacuvanaAdminUlogaNeDodeljujeAdminPristupBezPotvrde() {
        StanjeSesije stanje = StanjeSesije.izSacuvanihPodataka("uid", "uid", "ADMINISTRATOR");
        assertTrue(stanje.jePrijavljen());
        assertFalse(stanje.jeAdmin());
        assertEquals(Uloga.KORISNIK, stanje.getUloga());
    }

    @Test
    public void nepotpunaSesijaSeNeKoristi() {
        assertFalse(StanjeSesije.izSacuvanihPodataka("uid", "uid", null).jePrijavljen());
        assertFalse(StanjeSesije.izSacuvanihPodataka("uid", "uid", "NEPOZNATO").jePrijavljen());
    }

    @Test
    public void potvrdjeniAdministratorImaAdminPristup() {
        StanjeSesije stanje = StanjeSesije.prijavljen("uid", Uloga.ADMINISTRATOR);
        assertTrue(stanje.jeAdmin());
        assertEquals("uid", stanje.getKorisnikId());
    }
}
