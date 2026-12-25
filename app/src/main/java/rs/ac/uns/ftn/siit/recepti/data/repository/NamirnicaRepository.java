package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;

// Spisak namirnica iz Firestore-a. Ucitava se jednom i vazi za celu aplikaciju.
public class NamirnicaRepository {

    private static final String OZNAKA = "NamirnicaRepository";
    private static final String KOLEKCIJA = "namirnice";

    private static NamirnicaRepository instanca;

    private final MutableLiveData<List<Namirnica>> sveNamirnice = new MutableLiveData<>();
    private ListenerRegistration slusac;

    private NamirnicaRepository() {
    }

    public static synchronized NamirnicaRepository getInstance() {
        if (instanca == null) {
            instanca = new NamirnicaRepository();
        }
        return instanca;
    }

    // Lista sadrzi i obrisane namirnice, jer ih stari recepti i dalje koriste.
    public LiveData<List<Namirnica>> getSveNamirnice() {
        if (slusac == null) {
            slusac = FirebaseFirestore.getInstance().collection(KOLEKCIJA)
                    .addSnapshotListener(this::primi);
        }
        return sveNamirnice;
    }

    @Nullable
    public Namirnica pronadjiPoId(String id) {
        List<Namirnica> sve = getSveNamirnice().getValue();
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

    // Namirnica sa spiska kojoj je administrator upisao bar-kod.
    @Nullable
    public Namirnica pronadjiPoBarkodu(String barkod) {
        List<Namirnica> sve = getSveNamirnice().getValue();
        if (sve == null) {
            return null;
        }
        for (Namirnica namirnica : sve) {
            if (!namirnica.isObrisan() && barkod.equals(namirnica.getBarkod())) {
                return namirnica;
            }
        }
        return null;
    }

    private void primi(@Nullable QuerySnapshot snimak, @Nullable FirebaseFirestoreException greska) {
        if (greska != null) {
            Log.w(OZNAKA, "Namirnice nisu ucitane", greska);
            // Firestore posle greske prekida slusanje, pa ce sledeci poziv pokusati ponovo
            slusac = null;
            return;
        }
        if (snimak != null) {
            sveNamirnice.setValue(sortirane(snimak.toObjects(Namirnica.class)));
        }
    }

    private static List<Namirnica> sortirane(List<Namirnica> namirnice) {
        // Collator zna srpski redosled slova: c, č, ć, d, dž, đ...
        Collator redosled = Collator.getInstance(Locale.forLanguageTag("sr-Latn"));
        List<Namirnica> rezultat = new ArrayList<>(namirnice);
        rezultat.sort((a, b) -> redosled.compare(a.getNaziv(), b.getNaziv()));
        return rezultat;
    }
}