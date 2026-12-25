package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.DocumentReference;

import java.util.Comparator;
import java.util.Date;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.ListaKupovine;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaKupovine;

// Liste za kupovinu, u korisnici/{uid}/listeKupovine.
// Bez interneta Firestore cuva izmene na telefonu i sam ih salje kada se veza vrati.
public class ListaKupovineRepository {

    private static final String OZNAKA = "ListaKupovineRepository";

    private static ListaKupovineRepository instanca;

    private final FirebaseFirestore baza = FirebaseFirestore.getInstance();

    private ListaKupovineRepository() {
    }

    public static synchronized ListaKupovineRepository getInstance() {
        if (instanca == null) {
            instanca = new ListaKupovineRepository();
        }
        return instanca;
    }

    // Liste koje nisu arhivirane, najnovija prva. Vrednost je null ako citanje ne uspe.
    public LiveData<List<ListaKupovine>> getAktivne(String korisnikId) {
        return getListe(korisnikId, false);
    }

    public LiveData<List<ListaKupovine>> getArhivirane(String korisnikId) {
        return getListe(korisnikId, true);
    }

    private LiveData<List<ListaKupovine>> getListe(String korisnikId, boolean arhivirane) {
        return new PraceneListe(kolekcija(korisnikId)
                .whereEqualTo("obrisan", false)
                .whereEqualTo("arhivirana", arhivirane));
    }

    // Jedna lista. Vrednost je null ako je obrisana ili ako citanje ne uspe.
    public LiveData<ListaKupovine> getLista(String korisnikId, String listaId) {
        return new PracenaLista(kolekcija(korisnikId).document(listaId));
    }

    // Vraca id nove liste.
    public String kreiraj(String korisnikId, ListaKupovine lista) {
        lista.setDatumKreiranja(new Date());
        DocumentReference dokument = kolekcija(korisnikId).document();
        dokument.set(lista)
                .addOnFailureListener(e -> Log.e(OZNAKA, "Lista nije sacuvana", e));
        return dokument.getId();
    }

    // Menja samo podatke o listi. Namirnice na listi ostaju iste.
    public void izmeni(String korisnikId, ListaKupovine lista) {
        kolekcija(korisnikId).document(lista.getId())
                .update("naziv", lista.getNaziv(),
                        "planiraniDatum", lista.getPlaniraniDatum(),
                        "trajna", lista.isTrajna())
                .addOnFailureListener(e -> Log.e(OZNAKA, "Lista nije izmenjena", e));
    }

    // Upisuje sve namirnice liste odjednom, jer su one deo njenog dokumenta.
    // Oznaka arhivirana ide u istom upisu, da lista ne bi ostala izmenjena samo napola.
    public void sacuvajStavke(String korisnikId, String listaId, List<StavkaKupovine> stavke,
                              boolean arhivirana) {
        kolekcija(korisnikId).document(listaId)
                .update("stavke", stavke, "arhivirana", arhivirana)
                .addOnFailureListener(e -> Log.e(OZNAKA, "Namirnice nisu sacuvane", e));
    }
    public void obrisi(String korisnikId, String listaId) {
        kolekcija(korisnikId).document(listaId).update("obrisan", true)
                .addOnFailureListener(e -> Log.e(OZNAKA, "Lista nije obrisana", e));
    }

    private CollectionReference kolekcija(String korisnikId) {
        return baza.collection("korisnici").document(korisnikId).collection("listeKupovine");
    }

    // Prati promene u bazi samo dok neki ekran posmatra podatke.
    private static final class PraceneListe extends MutableLiveData<List<ListaKupovine>> {

        private final Query upit;
        private ListenerRegistration slusac;

        PraceneListe(Query upit) {
            this.upit = upit;
        }

        @Override
        protected void onActive() {
            slusac = upit.addSnapshotListener((snimak, greska) -> {
                if (greska != null || snimak == null) {
                    Log.e(OZNAKA, "Liste nisu ucitane", greska);
                    setValue(null);
                    return;
                }
                List<ListaKupovine> liste = snimak.toObjects(ListaKupovine.class);
                liste.sort(Comparator.comparing(ListaKupovine::getDatumKreiranja).reversed());
                setValue(liste);
            });
        }

        @Override
        protected void onInactive() {
            slusac.remove();
        }
    }


    // Isto kao PraceneListe, samo za jedan dokument.
    private static final class PracenaLista extends MutableLiveData<ListaKupovine> {

        private final DocumentReference dokument;
        private ListenerRegistration slusac;

        PracenaLista(DocumentReference dokument) {
            this.dokument = dokument;
        }

        @Override
        protected void onActive() {
            slusac = dokument.addSnapshotListener((snimak, greska) -> {
                if (greska != null || snimak == null) {
                    Log.e(OZNAKA, "Lista nije ucitana", greska);
                    setValue(null);
                    return;
                }
                ListaKupovine lista = snimak.toObject(ListaKupovine.class);
                setValue(lista == null || lista.isObrisan() ? null : lista);
            });
        }

        @Override
        protected void onInactive() {
            slusac.remove();
        }
    }
}