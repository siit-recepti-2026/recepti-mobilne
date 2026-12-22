package rs.ac.uns.ftn.siit.recepti.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaNamirnice;

public class NamirnicaRepository {

    private static NamirnicaRepository instanca;

    private final MutableLiveData<List<Namirnica>> sveNamirnice;

    private NamirnicaRepository() {
        // Privremeni podaci dok ne postoje Firebase projekat (Z6) i početni podaci (Z5).
        sveNamirnice = new MutableLiveData<>(privremeniPodaci());
    }

    public static synchronized NamirnicaRepository getInstance() {
        if (instanca == null) {
            instanca = new NamirnicaRepository();
        }
        return instanca;
    }

    public LiveData<List<Namirnica>> getSveNamirnice() {
        return sveNamirnice;
    }

    @Nullable
    public Namirnica pronadjiPoId(String id) {
        List<Namirnica> sve = sveNamirnice.getValue();
        if (sve == null) {
            return null;
        }
        for (Namirnica namirnica : sve) {
            if (namirnica.getId().equals(id)) {
                return namirnica;
            }
        }
        return null;
    }

    private List<Namirnica> privremeniPodaci() {
        List<Namirnica> lista = new ArrayList<>();
        lista.add(new Namirnica("n01", "Brašno", "zitarice", MernaJedinica.GRAM,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.singletonList("gluten")));
        lista.add(new Namirnica("n02", "Mleko", "mlecni", MernaJedinica.LITAR,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.singletonList("mleko")));
        lista.add(new Namirnica("n03", "Jaja", "ostalo", MernaJedinica.KOMAD,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.singletonList("jaja")));
        lista.add(new Namirnica("n04", "Šećer", "ostalo", MernaJedinica.GRAM,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.emptyList()));
        lista.add(new Namirnica("n05", "So", "zacini", MernaJedinica.KASICICA,
                VrstaNamirnice.GENERICKA, null, null, null, true,
                Collections.emptyList()));
        lista.add(new Namirnica("n06", "Biber", "zacini", MernaJedinica.KASICICA,
                VrstaNamirnice.GENERICKA, null, null, null, true,
                Collections.emptyList()));
        lista.add(new Namirnica("n07", "Pirinač", "zitarice", MernaJedinica.GRAM,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.emptyList()));
        lista.add(new Namirnica("n08", "Đumbir", "zacini", MernaJedinica.GRAM,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.emptyList()));
        lista.add(new Namirnica("n09", "Kikiriki", "orasasti", MernaJedinica.GRAM,
                VrstaNamirnice.GENERICKA, null, null, null, false,
                Collections.singletonList("kikiriki")));
        lista.add(new Namirnica("n10", "Jogurt 2,8%", "mlecni", MernaJedinica.MILILITAR,
                VrstaNamirnice.BRENDIRANA, "Imlek", "#1E88E5", null, false,
                Collections.singletonList("mleko")));
        lista.add(new Namirnica("n11", "Testenina penne", "zitarice", MernaJedinica.GRAM,
                VrstaNamirnice.BRENDIRANA, "Barilla", "#E53935", null, false,
                Arrays.asList("gluten", "jaja")));
        return lista;
    }
}