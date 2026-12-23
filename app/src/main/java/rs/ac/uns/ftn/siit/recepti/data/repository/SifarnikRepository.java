package rs.ac.uns.ftn.siit.recepti.data.repository;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import rs.ac.uns.ftn.siit.recepti.data.model.SifarnikStavka;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.VrstaSifarnika;

public final class SifarnikRepository {
    private static SifarnikRepository instanca;
    private final FirebaseFirestore baza = FirebaseFirestore.getInstance();
    private final Map<VrstaSifarnika, AktivneStavke> sifarnici = new EnumMap<>(VrstaSifarnika.class);

    private SifarnikRepository() { }

    public static synchronized SifarnikRepository getInstance() {
        if (instanca == null) instanca = new SifarnikRepository();
        return instanca;
    }

    public LiveData<List<SifarnikStavka>> getAktivne(VrstaSifarnika vrsta) {
        return podaci(vrsta);
    }

    public LiveData<Exception> getGreska(VrstaSifarnika vrsta) {
        return podaci(vrsta).greska;
    }

    @Nullable
    public SifarnikStavka pronadjiPoId(VrstaSifarnika vrsta, String id) {
        List<SifarnikStavka> stavke = podaci(vrsta).getValue();
        if (stavke != null) {
            for (SifarnikStavka stavka : stavke)
                if (stavka.getId().equals(id)) return stavka;
        }
        return null;
    }

    private synchronized AktivneStavke podaci(VrstaSifarnika vrsta) {
        return sifarnici.computeIfAbsent(vrsta, AktivneStavke::new);
    }

    static List<SifarnikStavka> aktivneSortirane(List<SifarnikStavka> ulaz) {
        Collator redosled = Collator.getInstance(Locale.forLanguageTag("sr-Latn"));
        List<SifarnikStavka> izlaz = new ArrayList<>();
        for (SifarnikStavka stavka : ulaz) {
            if (!stavka.isObrisan() && stavka.getNaziv() != null) izlaz.add(stavka);
        }
        izlaz.sort((a, b) -> redosled.compare(a.getNaziv(), b.getNaziv()));
        return Collections.unmodifiableList(izlaz);
    }

    private final class AktivneStavke extends MutableLiveData<List<SifarnikStavka>> {
        private final VrstaSifarnika vrsta;
        private final MutableLiveData<Exception> greska = new MutableLiveData<>();
        private ListenerRegistration slusac;

        AktivneStavke(VrstaSifarnika vrsta) {
            this.vrsta = vrsta;
        }

        @Override protected void onActive() {
            super.onActive();
            slusac = baza.collection(vrsta.getKolekcija()).whereEqualTo("obrisan", false)
                    .addSnapshotListener((snimak, e) -> {
                        if (e != null) {
                            greska.setValue(e);
                            return;
                        }
                        if (snimak != null) {
                            greska.setValue(null);
                            setValue(aktivneSortirane(snimak.toObjects(SifarnikStavka.class)));
                        }
                    });
        }

        @Override protected void onInactive() {
            if (slusac != null) {
                slusac.remove();
                slusac = null;
            }
            super.onInactive();
        }
    }
}
