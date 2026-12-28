package rs.ac.uns.ftn.siit.recepti.domain;

import androidx.annotation.Nullable;

import rs.ac.uns.ftn.siit.recepti.data.model.Komentar;

// Jedan red u prikazu diskusije: komentar i ono sto se vidi samo na ekranu.
public class StavkaDiskusije {

    private final Komentar komentar;
    private final String kome;
    private final int brojOdgovora;
    private final boolean otvorena;

    StavkaDiskusije(Komentar komentar, @Nullable String kome, int brojOdgovora, boolean otvorena) {
        this.komentar = komentar;
        this.kome = kome;
        this.brojOdgovora = brojOdgovora;
        this.otvorena = otvorena;
    }

    public Komentar getKomentar() { return komentar; }

    public boolean jeOdgovor() { return komentar.getRoditeljId() != null; }

    // Korisnicko ime onoga kome je odgovoreno; null kod komentara na recept i odgovora na njega
    @Nullable
    public String getKome() { return kome; }

    // Svi odgovori ispod ovog komentara, i odgovori na odgovore
    public int getBrojOdgovora() { return brojOdgovora; }

    // Da li su odgovori na glavni komentar prikazani
    public boolean jeOtvorena() { return otvorena; }
}