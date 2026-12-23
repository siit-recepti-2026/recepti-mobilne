package rs.ac.uns.ftn.siit.recepti.data.model;

import androidx.annotation.Nullable;

import rs.ac.uns.ftn.siit.recepti.data.model.enums.Uloga;

public final class StanjeSesije {
    private final String korisnikId;
    private final Uloga uloga;

    private StanjeSesije(@Nullable String korisnikId, @Nullable Uloga uloga) {
        this.korisnikId = korisnikId;
        this.uloga = uloga;
    }

    public static StanjeSesije gost() {
        return new StanjeSesije(null, null);
    }

    public static StanjeSesije prijavljen(String korisnikId, Uloga uloga) {
        return new StanjeSesije(korisnikId, uloga);
    }

    public static StanjeSesije izSacuvanihPodataka(String uid, @Nullable String sacuvanUid,
                                                  @Nullable String sacuvanaUloga) {
        if (uid.equals(sacuvanUid) &&
                ("KORISNIK".equals(sacuvanaUloga) || "ADMINISTRATOR".equals(sacuvanaUloga))) {
            return prijavljen(uid, Uloga.KORISNIK);
        }
        return gost();
    }

    @Nullable
    public String getKorisnikId() {
        return korisnikId;
    }

    @Nullable
    public Uloga getUloga() {
        return uloga;
    }

    public boolean jePrijavljen() {
        return korisnikId != null;
    }

    public boolean jeAdmin() {
        return jePrijavljen() && uloga == Uloga.ADMINISTRATOR;
    }
}
