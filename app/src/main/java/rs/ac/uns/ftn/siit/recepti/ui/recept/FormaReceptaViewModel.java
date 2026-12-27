package rs.ac.uns.ftn.siit.recepti.ui.recept;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import rs.ac.uns.ftn.siit.recepti.data.model.KorakPripreme;
import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.data.model.Namirnica;
import rs.ac.uns.ftn.siit.recepti.data.model.Recept;
import rs.ac.uns.ftn.siit.recepti.data.model.StavkaRecepta;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.TipPripreme;
import rs.ac.uns.ftn.siit.recepti.data.repository.NamirnicaRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.ReceptRepository;
import rs.ac.uns.ftn.siit.recepti.data.repository.SlikaRepository;
import rs.ac.uns.ftn.siit.recepti.domain.GreskaRecepta;
import rs.ac.uns.ftn.siit.recepti.domain.NeispravanReceptException;
import rs.ac.uns.ftn.siit.recepti.domain.ValidacijaRecepta;
import rs.ac.uns.ftn.siit.recepti.util.Callback;

// Nacrt recepta dok korisnik popunjava formu, za novi recept i za izmenu (#17).
// Brojevi se cuvaju kao uneti tekst, a u brojeve se pretvaraju tek pri cuvanju,
// da kucanje ("1,") ne bi pravilo greske.
public class FormaReceptaViewModel extends ViewModel {

    private static final String TAG = "FormaRecepta";

    public static class UnosSastojka {
        public final Namirnica namirnica;
        public String kolicina = "";
        public MernaJedinica jedinica;

        UnosSastojka(Namirnica namirnica) {
            this.namirnica = namirnica;
            this.jedinica = namirnica.getMernaJedinica();
        }
    }

    public static class UnosKoraka {
        public String naslov = "";
        public String opis = "";
        public TipPripreme tip;
        public String trajanje = "";
        public final List<String> slike = new ArrayList<>();
    }

    public enum CiljSlike { GLAVNA, DODATNA, KORAK }

    public enum Ishod { OBJAVLJEN, IZMENJEN, GRESKA_PROVERE, GRESKA_CUVANJA, GRESKA_SLIKE }

    public enum Ucitavanje { UCITAVA, UCITAN, NEDOSTUPAN }

    private final SlikaRepository slike = SlikaRepository.getInstance();

    private String naziv = "";
    private String tipJelaId;
    private final Set<String> tipoviObroka = new LinkedHashSet<>();
    private final Set<String> tipoviIshrane = new LinkedHashSet<>();
    private String porcije = "";
    private String vreme = "";
    private String video = "";
    private String prica = "";
    private Lokacija poreklo;
    private String glavnaSlika;
    private final List<String> dodatneSlike = new ArrayList<>();
    private final List<UnosSastojka> sastojci = new ArrayList<>();
    private final List<UnosKoraka> koraci = new ArrayList<>();

    // Slike koje je ova forma upisala; brisu se ako recept ne bude sacuvan
    private final Set<String> otpremljene = new HashSet<>();
    // Kod izmene: slike recepta iz baze. Ako ih korisnik ukloni, brisu se tek posle uspesnog cuvanja,
    // da recept nikad ne pokazuje na sliku koje vise nema.
    private final Set<String> originalneSlike = new HashSet<>();
    private final List<String> zaBrisanjePosleCuvanja = new ArrayList<>();
    private String receptId;
    private boolean izmenjeno;
    private final MutableLiveData<Ucitavanje> ucitavanje = new MutableLiveData<>(Ucitavanje.UCITAN);
    private Observer<?> cekanje;
    private LiveData<?> cekaniIzvor;
    private CiljSlike cilj = CiljSlike.GLAVNA;
    private int ciljKorak = -1;

    private final MutableLiveData<Integer> otpremanje = new MutableLiveData<>(0);
    private final MutableLiveData<Long> promenaSlika = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> promenaSastojaka = new MutableLiveData<>(0L);
    private final MutableLiveData<Long> promenaKoraka = new MutableLiveData<>(0L);
    private final MutableLiveData<Boolean> cuvanje = new MutableLiveData<>(false);
    private final MutableLiveData<List<GreskaRecepta>> greske = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Ishod> ishod = new MutableLiveData<>();
    private String objavljenId;

    public FormaReceptaViewModel() {
        koraci.add(new UnosKoraka());
    }

    // Izmena postojeceg recepta

    public boolean jeIzmena() { return receptId != null; }
    public LiveData<Ucitavanje> getUcitavanje() { return ucitavanje; }

    public void ucitaj(String id) {
        if (receptId != null) {
            return;
        }
        receptId = id;
        koraci.clear();
        ucitavanje.setValue(Ucitavanje.UCITAVA);
        LiveData<Recept> izvor = ReceptRepository.getInstance().getRecept(id);
        cekaj(izvor, recept -> {
            if (recept == null) {
                ucitavanje.setValue(Ucitavanje.NEDOSTUPAN);
                return;
            }
            // Sastojci se prikazuju sa podacima namirnice (boja brenda, "po ukusu"), pa se ceka i spisak namirnica
            cekaj(NamirnicaRepository.getInstance().getSveNamirnice(), namirnice -> popuni(recept));
        });
    }

    // Recept i spisak namirnica dobijaju vrednost tek kad podaci stignu, pa je dovoljna prva vrednost
    private <T> void cekaj(LiveData<T> izvor, Observer<T> posle) {
        Observer<T> jednom = new Observer<T>() {
            @Override
            public void onChanged(T vrednost) {
                izvor.removeObserver(this);
                cekanje = null;
                cekaniIzvor = null;
                posle.onChanged(vrednost);
            }
        };
        cekanje = jednom;
        cekaniIzvor = izvor;
        izvor.observeForever(jednom);
    }

    private void popuni(Recept r) {
        naziv = tekst(r.getNaziv());
        tipJelaId = r.getTipJelaId();
        if (r.getTipoviObrokaIds() != null) tipoviObroka.addAll(r.getTipoviObrokaIds());
        if (r.getTipoviIshraneIds() != null) tipoviIshrane.addAll(r.getTipoviIshraneIds());
        porcije = r.getBrojPorcija() > 0 ? String.valueOf(r.getBrojPorcija()) : "";
        vreme = r.getUkupnoVremeMin() > 0 ? String.valueOf(r.getUkupnoVremeMin()) : "";
        video = tekst(r.getVideo());
        prica = tekst(r.getPrica());
        poreklo = r.getPoreklo();
        glavnaSlika = r.getGlavnaSlikaId();
        if (glavnaSlika != null) originalneSlike.add(glavnaSlika);
        if (r.getDodatneSlikeIds() != null) {
            dodatneSlike.addAll(r.getDodatneSlikeIds());
            originalneSlike.addAll(r.getDodatneSlikeIds());
        }

        DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
        if (r.getSastojci() != null) {
            for (StavkaRecepta stavka : r.getSastojci()) {
                Namirnica n = NamirnicaRepository.getInstance().pronadjiPoId(stavka.getNamirnicaId());
                if (n == null) {
                    // Namirnica vise ne postoji u bazi: ostaje sa podacima iz recepta
                    n = new Namirnica();
                    n.setId(stavka.getNamirnicaId());
                    n.setNaziv(stavka.getNaziv());
                    n.setMernaJedinica(stavka.getMernaJedinica());
                    n.setDozvoljenaBezKolicine(true);
                }
                UnosSastojka unos = new UnosSastojka(n);
                unos.kolicina = stavka.getKolicina() == null ? "" : format.format(stavka.getKolicina());
                if (stavka.getMernaJedinica() != null) unos.jedinica = stavka.getMernaJedinica();
                sastojci.add(unos);
            }
        }
        if (r.getKoraci() != null) {
            for (KorakPripreme k : r.getKoraci()) {
                UnosKoraka unos = new UnosKoraka();
                unos.naslov = tekst(k.getNaslov());
                unos.opis = tekst(k.getOpis());
                unos.tip = k.getTipPripreme();
                unos.trajanje = k.getTrajanjeMin() == null ? "" : String.valueOf(k.getTrajanjeMin());
                if (k.getSlikeIds() != null) {
                    unos.slike.addAll(k.getSlikeIds());
                    originalneSlike.addAll(k.getSlikeIds());
                }
                koraci.add(unos);
            }
        }
        if (koraci.isEmpty()) {
            koraci.add(new UnosKoraka());
        }
        izmenjeno = false;
        ucitavanje.setValue(Ucitavanje.UCITAN);
        obavesti(promenaSlika);
        obavesti(promenaSastojaka);
        obavesti(promenaKoraka);
    }

    private static String tekst(@Nullable String vrednost) {
        return vrednost == null ? "" : vrednost;
    }

    public void oznaciIzmenu() {
        izmenjeno = true;
    }

    // Tekstualna polja; izmena se pamti samo kad se vrednost stvarno promeni (ne pri vracanju stanja ekrana)

    public String getNaziv() { return naziv; }
    public void setNaziv(String naziv) { if (!naziv.equals(this.naziv)) { this.naziv = naziv; izmenjeno = true; } }
    public String getTipJelaId() { return tipJelaId; }
    public void setTipJelaId(String tipJelaId) { this.tipJelaId = tipJelaId; izmenjeno = true; }
    public Set<String> getTipoviObroka() { return tipoviObroka; }
    public Set<String> getTipoviIshrane() { return tipoviIshrane; }
    public String getPorcije() { return porcije; }
    public void setPorcije(String porcije) { if (!porcije.equals(this.porcije)) { this.porcije = porcije; izmenjeno = true; } }
    public String getVreme() { return vreme; }
    public void setVreme(String vreme) { if (!vreme.equals(this.vreme)) { this.vreme = vreme; izmenjeno = true; } }
    public String getVideo() { return video; }
    public void setVideo(String video) { if (!video.equals(this.video)) { this.video = video; izmenjeno = true; } }
    public String getPrica() { return prica; }
    public void setPrica(String prica) { if (!prica.equals(this.prica)) { this.prica = prica; izmenjeno = true; } }
    @Nullable public Lokacija getPoreklo() { return poreklo; }
    public void setPoreklo(@Nullable Lokacija poreklo) { this.poreklo = poreklo; izmenjeno = true; }

    // Slike

    @Nullable public String getGlavnaSlika() { return glavnaSlika; }
    public List<String> getDodatneSlike() { return dodatneSlike; }
    public LiveData<Integer> getOtpremanje() { return otpremanje; }
    public LiveData<Long> getPromenaSlika() { return promenaSlika; }

    public boolean mozeJosDodatnih() {
        return dodatneSlike.size() < ValidacijaRecepta.MAX_DODATNIH_SLIKA;
    }

    public boolean mozeJosSlikaKoraka(int korak) {
        return koraci.get(korak).slike.size() < ValidacijaRecepta.MAX_SLIKA_KORAKA;
    }

    // Cilj se pamti pre otvaranja galerije ili kamere, jer se ekran u medjuvremenu moze ponovo napraviti
    public void postaviCilj(CiljSlike cilj, int korak) {
        this.cilj = cilj;
        this.ciljKorak = korak;
    }

    public void otpremiSliku(Context context, Uri uri) {
        CiljSlike zaCilj = cilj;
        UnosKoraka zaKorak = zaCilj == CiljSlike.KORAK && ciljKorak >= 0 && ciljKorak < koraci.size()
                ? koraci.get(ciljKorak) : null;
        otpremanje.setValue(otpremanje.getValue() + 1);
        slike.sacuvaj(context, uri, new Callback<String>() {
            @Override
            public void uspeh(String slikaId) {
                otpremanje.setValue(otpremanje.getValue() - 1);
                otpremljene.add(slikaId);
                izmenjeno = true;
                if (zaCilj == CiljSlike.GLAVNA) {
                    if (glavnaSlika != null) {
                        ukloniIzForme(glavnaSlika);
                    }
                    glavnaSlika = slikaId;
                } else if (zaCilj == CiljSlike.DODATNA) {
                    dodatneSlike.add(slikaId);
                } else if (zaKorak != null && koraci.contains(zaKorak)) {
                    zaKorak.slike.add(slikaId);
                    obavesti(promenaKoraka);
                } else {
                    obrisiSliku(slikaId);
                }
                obavesti(promenaSlika);
            }

            @Override
            public void greska(Exception e) {
                otpremanje.setValue(otpremanje.getValue() - 1);
                ishod.setValue(Ishod.GRESKA_SLIKE);
            }
        });
    }

    public void ukloniGlavnuSliku() {
        if (glavnaSlika != null) {
            ukloniIzForme(glavnaSlika);
            glavnaSlika = null;
            obavesti(promenaSlika);
        }
    }

    public void ukloniDodatnuSliku(String slikaId) {
        if (dodatneSlike.remove(slikaId)) {
            ukloniIzForme(slikaId);
            obavesti(promenaSlika);
        }
    }

    public void ukloniSlikuKoraka(int korak, String slikaId) {
        if (koraci.get(korak).slike.remove(slikaId)) {
            ukloniIzForme(slikaId);
            obavesti(promenaKoraka);
        }
    }

    // Sastojci

    public List<UnosSastojka> getSastojci() { return sastojci; }
    public LiveData<Long> getPromenaSastojaka() { return promenaSastojaka; }

    // false ako je namirnica vec na listi
    public boolean dodajSastojak(Namirnica namirnica) {
        for (UnosSastojka s : sastojci) {
            if (s.namirnica.getId().equals(namirnica.getId())) {
                return false;
            }
        }
        sastojci.add(new UnosSastojka(namirnica));
        izmenjeno = true;
        obavesti(promenaSastojaka);
        return true;
    }

    public void ukloniSastojak(int indeks) {
        sastojci.remove(indeks);
        izmenjeno = true;
        obavesti(promenaSastojaka);
    }

    // Koraci

    public List<UnosKoraka> getKoraci() { return koraci; }
    public LiveData<Long> getPromenaKoraka() { return promenaKoraka; }

    public void dodajKorak() {
        koraci.add(new UnosKoraka());
        izmenjeno = true;
        obavesti(promenaKoraka);
    }

    public void ukloniKorak(int indeks) {
        for (String slikaId : koraci.remove(indeks).slike) {
            ukloniIzForme(slikaId);
        }
        izmenjeno = true;
        obavesti(promenaKoraka);
    }

    // smer je -1 (gore) ili +1 (dole)
    public void pomeriKorak(int indeks, int smer) {
        int novi = indeks + smer;
        if (novi < 0 || novi >= koraci.size()) {
            return;
        }
        Collections.swap(koraci, indeks, novi);
        izmenjeno = true;
        obavesti(promenaKoraka);
    }

    // Objava

    public LiveData<Boolean> getCuvanje() { return cuvanje; }
    public LiveData<List<GreskaRecepta>> getGreske() { return greske; }
    public LiveData<Ishod> getIshod() { return ishod; }
    @Nullable public String getObjavljenId() { return objavljenId; }

    public void ishodObradjen() {
        ishod.setValue(null);
    }

    // Za izmenu: da li je nesto promenjeno; za novi recept: da li je nesto uneto
    public boolean imaSadrzaja() {
        if (jeIzmena()) {
            return izmenjeno;
        }
        return !naziv.trim().isEmpty() || glavnaSlika != null || !dodatneSlike.isEmpty()
                || !sastojci.isEmpty() || koraci.size() > 1 || !koraci.get(0).opis.trim().isEmpty()
                || !prica.trim().isEmpty();
    }

    public void sacuvaj() {
        if (Boolean.TRUE.equals(cuvanje.getValue()) || otpremanje.getValue() > 0) {
            return;
        }
        Recept recept = napraviRecept();
        List<GreskaRecepta> nadjene = ValidacijaRecepta.proveri(recept, NamirnicaRepository.getInstance()::pronadjiPoId);
        greske.setValue(nadjene);
        if (!nadjene.isEmpty()) {
            ishod.setValue(Ishod.GRESKA_PROVERE);
            return;
        }
        cuvanje.setValue(true);
        if (jeIzmena()) {
            recept.setId(receptId);
            ReceptRepository.getInstance().izmeni(recept, new Callback<Void>() {
                @Override
                public void uspeh(Void v) {
                    cuvanje.setValue(false);
                    objavljenId = receptId;
                    otpremljene.clear();
                    for (String slikaId : zaBrisanjePosleCuvanja) {
                        obrisiSliku(slikaId);
                    }
                    zaBrisanjePosleCuvanja.clear();
                    izmenjeno = false;
                    ishod.setValue(Ishod.IZMENJEN);
                }

                @Override
                public void greska(Exception e) {
                    neuspehCuvanja(e);
                }
            });
            return;
        }
        ReceptRepository.getInstance().kreiraj(recept, new Callback<String>() {
            @Override
            public void uspeh(String receptId) {
                cuvanje.setValue(false);
                objavljenId = receptId;
                otpremljene.clear();
                ishod.setValue(Ishod.OBJAVLJEN);
            }

            @Override
            public void greska(Exception e) {
                neuspehCuvanja(e);
            }
        });
    }

    private void neuspehCuvanja(Exception e) {
        cuvanje.setValue(false);
        if (e instanceof NeispravanReceptException) {
            greske.setValue(((NeispravanReceptException) e).getGreske());
            ishod.setValue(Ishod.GRESKA_PROVERE);
        } else {
            ishod.setValue(Ishod.GRESKA_CUVANJA);
        }
    }

    Recept napraviRecept() {
        Recept r = new Recept();
        r.setNaziv(naziv.trim());
        r.setTipJelaId(tipJelaId);
        r.setTipoviObrokaIds(new ArrayList<>(tipoviObroka));
        r.setTipoviIshraneIds(new ArrayList<>(tipoviIshrane));
        r.setBrojPorcija(ceoBroj(porcije, 0));
        r.setUkupnoVremeMin(ceoBroj(vreme, 0));
        r.setGlavnaSlikaId(glavnaSlika);
        r.setDodatneSlikeIds(new ArrayList<>(dodatneSlike));
        r.setVideo(video.trim().isEmpty() ? null : video.trim());
        r.setPoreklo(poreklo);
        r.setPrica(prica.trim().isEmpty() ? null : prica.trim());

        List<StavkaRecepta> stavke = new ArrayList<>();
        for (UnosSastojka s : sastojci) {
            StavkaRecepta stavka = new StavkaRecepta();
            stavka.setNamirnicaId(s.namirnica.getId());
            stavka.setNaziv(s.namirnica.getNaziv());
            Double kolicina = s.kolicina.trim().isEmpty() ? null : decimalniBroj(s.kolicina);
            stavka.setKolicina(kolicina);
            stavka.setMernaJedinica(kolicina == null ? null : s.jedinica);
            stavke.add(stavka);
        }
        r.setSastojci(stavke);

        List<KorakPripreme> lista = new ArrayList<>();
        for (UnosKoraka k : koraci) {
            KorakPripreme korak = new KorakPripreme();
            korak.setNaslov(k.naslov.trim().isEmpty() ? null : k.naslov.trim());
            korak.setOpis(k.opis.trim());
            korak.setTipPripreme(k.tip);
            korak.setTrajanjeMin(k.trajanje.trim().isEmpty() ? null : ceoBroj(k.trajanje, -1));
            korak.setSlikeIds(new ArrayList<>(k.slike));
            lista.add(korak);
        }
        r.setKoraci(lista);
        return r;
    }

    // Neispravan unos postaje vrednost koju validacija odbija, pa se greska prikaze uz polje
    private static int ceoBroj(String tekst, int akoNeValja) {
        try {
            return Integer.parseInt(tekst.trim());
        } catch (NumberFormatException e) {
            return akoNeValja;
        }
    }

    private static Double decimalniBroj(String tekst) {
        try {
            return Double.parseDouble(tekst.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return -1.0;
        }
    }

    // Slika iz baze se brise tek posle cuvanja; nova slika iz ove forme odmah
    private void ukloniIzForme(String slikaId) {
        if (originalneSlike.contains(slikaId)) {
            zaBrisanjePosleCuvanja.add(slikaId);
        } else {
            obrisiSliku(slikaId);
        }
    }

    private void obrisiSliku(String slikaId) {
        otpremljene.remove(slikaId);
        slike.obrisi(slikaId, new Callback<Void>() {
            @Override
            public void uspeh(Void v) {
            }

            @Override
            public void greska(Exception e) {
                Log.w(TAG, "Brisanje slike " + slikaId + " nije uspelo", e);
            }
        });
    }

    private static void obavesti(MutableLiveData<Long> promena) {
        promena.setValue(promena.getValue() + 1);
    }

    // Forma je napustena bez cuvanja: nove slike koje niko ne koristi se brisu, a slike recepta ostaju
    @SuppressWarnings("unchecked")
    @Override
    protected void onCleared() {
        if (cekaniIzvor != null && cekanje != null) {
            ((LiveData<Object>) cekaniIzvor).removeObserver((Observer<Object>) cekanje);
        }
        for (String slikaId : new ArrayList<>(otpremljene)) {
            obrisiSliku(slikaId);
        }
    }
}
