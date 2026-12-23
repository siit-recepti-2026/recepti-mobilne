package rs.ac.uns.ftn.siit.recepti.data.repository;

import org.junit.Test;
import java.util.Arrays;
import java.util.List;
import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import static org.junit.Assert.*;

public class SifarnikRepositoryTest {
    @Test public void aktivneStavkeSuSortirane() {
        List<SifarnikStavka> rezultat = SifarnikRepository.aktivneSortirane(Arrays.asList(
                new SifarnikStavka("3", "Voće", null, false),
                new SifarnikStavka("2", "Meso", null, true),
                new SifarnikStavka("1", "Riba", null, false)));
        assertEquals(2, rezultat.size());
        assertEquals("Riba", rezultat.get(0).getNaziv());
        assertEquals("Voće", rezultat.get(1).getNaziv());
    }
}
