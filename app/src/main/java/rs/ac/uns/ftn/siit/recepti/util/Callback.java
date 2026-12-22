package rs.ac.uns.ftn.siit.recepti.util;

// Odgovor na upis u bazu: uspeh sa rezultatom ili greska.
// Koristi se kada ekran treba da zna da li je upis uspeo, na primer da prikaze poruku.
public interface Callback<T> {

    void uspeh(T rezultat);

    void greska(Exception e);
}
