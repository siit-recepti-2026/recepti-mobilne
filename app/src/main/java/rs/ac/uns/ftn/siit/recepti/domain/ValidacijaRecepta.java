package rs.ac.uns.ftn.siit.recepti.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import androidx.annotation.Nullable;

import rs.ac.uns.ftn.siit.recepti.data.model.KorakPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.GreskaRecepta.Vrsta;

// Provera recepta pre upisa. Limiti su isti kao na serveru (ISS), da se podaci ne razlikuju.
// Pravila u Firestore-u proveravaju osnovno, a ova klasa i svaki sastojak i korak,
// jer pravila ne mogu da prolaze kroz elemente liste.
public final class ValidacijaRecepta {

    public static final int MAX_NAZIV = 200;
    public static final int MIN_PORCIJA = 1;
    public static final int MAX_PORCIJA = 100;
    public static final int MIN_VREME_MIN = 1;
    public static final int MAX_VREME_MIN = 10080; // 7 dana
    public static final int MAX_DODATNIH_SLIKA = 10;
    public static final int MAX_VIDEO = 500;
    public static final int MAX_PRICA = 5000;
    public static final int MAX_OPIS_IZMENA = 2000;
    public static final int MAX_SASTOJAKA = 100;
    public static final int MAX_KORAKA = 50;
    public static final int MAX_NASLOV_KORAKA = 200;
    public static final int MAX_OPIS_KORAKA = 4000;
    public static final int MAX_TRAJANJE_MIN = 10080;
    public static final int MAX_SLIKA_KORAKA = 10;

    private static final Pattern VIDEO_LINK = Pattern.compile("^https?://\\S+$");

    private ValidacijaRecepta() {
    }

    // Vraca sve pronadjene greske; prazna lista znaci da je recept ispravan.
    public static List<GreskaRecepta> proveri(Recept recept) {
        return proveri(recept, null);
    }

    // Sa izvorom namirnica proverava se i da li namirnica sme bez kolicine ("so po ukusu").
    public static List<GreskaRecepta> proveri(Recept recept, @Nullable AlergeniRecepta.Namirnice namirnice) {
        List<GreskaRecepta> greske = new ArrayList<>();

        if (prazno(recept.getNaziv())) {
            greske.add(new GreskaRecepta(Vrsta.NAZIV_OBAVEZAN));
        } else if (recept.getNaziv().trim().length() > MAX_NAZIV) {
            greske.add(new GreskaRecepta(Vrsta.NAZIV_PREDUGACAK));
        }
        if (prazno(recept.getTipJelaId())) {
            greske.add(new GreskaRecepta(Vrsta.TIP_JELA_OBAVEZAN));
        }
        if (praznaLista(recept.getTipoviObrokaIds())) {
            greske.add(new GreskaRecepta(Vrsta.TIP_OBROKA_OBAVEZAN));
        }
        if (praznaLista(recept.getTipoviIshraneIds())) {
            greske.add(new GreskaRecepta(Vrsta.TIP_ISHRANE_OBAVEZAN));
        }
        if (recept.getBrojPorcija() < MIN_PORCIJA || recept.getBrojPorcija() > MAX_PORCIJA) {
            greske.add(new GreskaRecepta(Vrsta.BROJ_PORCIJA_NEISPRAVAN));
        }
        if (recept.getUkupnoVremeMin() < MIN_VREME_MIN || recept.getUkupnoVremeMin() > MAX_VREME_MIN) {
            greske.add(new GreskaRecepta(Vrsta.VREME_PRIPREME_NEISPRAVNO));
        }
        if (prazno(recept.getGlavnaSlikaId())) {
            greske.add(new GreskaRecepta(Vrsta.GLAVNA_SLIKA_OBAVEZNA));
        }
        if (recept.getDodatneSlikeIds() != null && recept.getDodatneSlikeIds().size() > MAX_DODATNIH_SLIKA) {
            greske.add(new GreskaRecepta(Vrsta.PREVISE_DODATNIH_SLIKA));
        }
        if (!prazno(recept.getVideo())) {
            String video = recept.getVideo().trim();
            if (video.length() > MAX_VIDEO) {
                greske.add(new GreskaRecepta(Vrsta.VIDEO_PREDUGACAK));
            } else if (!VIDEO_LINK.matcher(video).matches()) {
                greske.add(new GreskaRecepta(Vrsta.VIDEO_NEISPRAVAN));
            }
        }
        if (recept.getPrica() != null && recept.getPrica().length() > MAX_PRICA) {
            greske.add(new GreskaRecepta(Vrsta.PRICA_PREDUGACKA));
        }
        if (recept.getOpisIzmena() != null && recept.getOpisIzmena().length() > MAX_OPIS_IZMENA) {
            greske.add(new GreskaRecepta(Vrsta.OPIS_IZMENA_PREDUGACAK));
        }

        proveriSastojke(recept.getSastojci(), namirnice, greske);
        proveriKorake(recept.getKoraci(), greske);
        return greske;
    }

    private static void proveriSastojke(List<StavkaRecepta> sastojci, @Nullable AlergeniRecepta.Namirnice namirnice,
                                        List<GreskaRecepta> greske) {
        if (praznaLista(sastojci)) {
            greske.add(new GreskaRecepta(Vrsta.SASTOJAK_OBAVEZAN));
            return;
        }
        if (sastojci.size() > MAX_SASTOJAKA) {
            greske.add(new GreskaRecepta(Vrsta.PREVISE_SASTOJAKA));
        }
        for (int i = 0; i < sastojci.size(); i++) {
            StavkaRecepta stavka = sastojci.get(i);
            if (stavka == null || prazno(stavka.getNamirnicaId())) {
                greske.add(new GreskaRecepta(Vrsta.NAMIRNICA_OBAVEZNA, i));
                continue;
            }
            // Kolicina moze da izostane samo kod namirnica oznacenih za to ("so po ukusu");
            // ako je navedena, mora biti pozitivna i imati jedinicu
            if (stavka.getKolicina() == null) {
                Namirnica namirnica = namirnice == null ? null : namirnice.pronadji(stavka.getNamirnicaId());
                if (namirnica != null && !namirnica.isDozvoljenaBezKolicine()) {
                    greske.add(new GreskaRecepta(Vrsta.KOLICINA_OBAVEZNA, i));
                }
            } else {
                if (stavka.getKolicina() <= 0) {
                    greske.add(new GreskaRecepta(Vrsta.KOLICINA_NEISPRAVNA, i));
                }
                if (stavka.getMernaJedinica() == null) {
                    greske.add(new GreskaRecepta(Vrsta.MERNA_JEDINICA_OBAVEZNA, i));
                }
            }
        }
    }

    private static void proveriKorake(List<KorakPripreme> koraci, List<GreskaRecepta> greske) {
        if (praznaLista(koraci)) {
            greske.add(new GreskaRecepta(Vrsta.KORAK_OBAVEZAN));
            return;
        }
        if (koraci.size() > MAX_KORAKA) {
            greske.add(new GreskaRecepta(Vrsta.PREVISE_KORAKA));
        }
        for (int i = 0; i < koraci.size(); i++) {
            KorakPripreme korak = koraci.get(i);
            if (korak == null) {
                greske.add(new GreskaRecepta(Vrsta.OPIS_KORAKA_OBAVEZAN, i));
                continue;
            }
            if (korak.getNaslov() != null && korak.getNaslov().length() > MAX_NASLOV_KORAKA) {
                greske.add(new GreskaRecepta(Vrsta.NASLOV_KORAKA_PREDUGACAK, i));
            }
            if (prazno(korak.getOpis())) {
                greske.add(new GreskaRecepta(Vrsta.OPIS_KORAKA_OBAVEZAN, i));
            } else if (korak.getOpis().length() > MAX_OPIS_KORAKA) {
                greske.add(new GreskaRecepta(Vrsta.OPIS_KORAKA_PREDUGACAK, i));
            }
            if (korak.getTipPripreme() == null) {
                greske.add(new GreskaRecepta(Vrsta.TIP_PRIPREME_OBAVEZAN, i));
            } else if (korak.getTrajanjeMin() == null && korak.getTipPripreme().isTrajanjeObavezno()) {
                greske.add(new GreskaRecepta(Vrsta.TRAJANJE_OBAVEZNO, i));
            }
            if (korak.getTrajanjeMin() != null
                    && (korak.getTrajanjeMin() < 1 || korak.getTrajanjeMin() > MAX_TRAJANJE_MIN)) {
                greske.add(new GreskaRecepta(Vrsta.TRAJANJE_NEISPRAVNO, i));
            }
            if (korak.getSlikeIds() != null && korak.getSlikeIds().size() > MAX_SLIKA_KORAKA) {
                greske.add(new GreskaRecepta(Vrsta.PREVISE_SLIKA_KORAKA, i));
            }
        }
    }

    private static boolean prazno(String tekst) {
        return tekst == null || tekst.trim().isEmpty();
    }

    private static boolean praznaLista(List<?> lista) {
        return lista == null || lista.isEmpty();
    }
}
