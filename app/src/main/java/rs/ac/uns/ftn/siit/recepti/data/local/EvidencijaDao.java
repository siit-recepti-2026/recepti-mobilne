package rs.ac.uns.ftn.siit.recepti.data.local;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import rs.ac.uns.ftn.siit.recepti.data.model.StavkaEvidencije;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;

// Upiti nad tabelom evidencija. Pozivaju se samo iz EvidencijaRepository, van glavne niti.
public class EvidencijaDao {

    private static final String USLOV_STAVKA =
            SQLiteHelper.KOLONA_ID + " = ? AND " + SQLiteHelper.KOLONA_KORISNIK_ID + " = ?";

    private final SQLiteHelper helper;

    public EvidencijaDao(Context context) {
        helper = new SQLiteHelper(context);
    }

    // Nova stavka se dodaje, a postojeca sa istim id-jem se zamenjuje.
    public void sacuvaj(String korisnikId, StavkaEvidencije stavka) {
        helper.getWritableDatabase().replaceOrThrow(SQLiteHelper.TABELA_EVIDENCIJA, null,
                vrednosti(korisnikId, stavka, false));
    }

    // Stavka iz Firestore-a. Upisuje se samo ako je nema lokalno ili ako je novija od lokalne.
    public void primi(String korisnikId, StavkaEvidencije stavka) {
        ContentValues vrednosti = vrednosti(korisnikId, stavka, true);
        SQLiteDatabase baza = helper.getWritableDatabase();
        baza.update(SQLiteHelper.TABELA_EVIDENCIJA, vrednosti,
                USLOV_STAVKA + " AND " + SQLiteHelper.KOLONA_IZMENJENO + " < ?",
                new String[]{stavka.getId(), korisnikId, String.valueOf(stavka.getIzmenjeno())});
        baza.insertWithOnConflict(SQLiteHelper.TABELA_EVIDENCIJA, null, vrednosti,
                SQLiteDatabase.CONFLICT_IGNORE);
    }

    // Ako je stavka u medjuvremenu ponovo izmenjena, vreme se razlikuje i ona ostaje neposlata.
    public void oznaciPoslatu(String korisnikId, StavkaEvidencije stavka) {
        ContentValues vrednosti = new ContentValues();
        vrednosti.put(SQLiteHelper.KOLONA_SINHRONIZOVANO, 1);
        helper.getWritableDatabase().update(SQLiteHelper.TABELA_EVIDENCIJA, vrednosti,
                USLOV_STAVKA + " AND " + SQLiteHelper.KOLONA_IZMENJENO + " = ?",
                new String[]{stavka.getId(), korisnikId, String.valueOf(stavka.getIzmenjeno())});
    }

    private ContentValues vrednosti(String korisnikId, StavkaEvidencije stavka,
                                    boolean sinhronizovano) {
        ContentValues vrednosti = new ContentValues();
        vrednosti.put(SQLiteHelper.KOLONA_ID, stavka.getId());
        vrednosti.put(SQLiteHelper.KOLONA_KORISNIK_ID, korisnikId);
        vrednosti.put(SQLiteHelper.KOLONA_NAMIRNICA_ID, stavka.getNamirnicaId());
        vrednosti.put(SQLiteHelper.KOLONA_NAZIV, stavka.getNaziv());
        vrednosti.put(SQLiteHelper.KOLONA_BREND, stavka.getBrend());
        vrednosti.put(SQLiteHelper.KOLONA_KOLICINA, stavka.getKolicina());
        vrednosti.put(SQLiteHelper.KOLONA_MERNA_JEDINICA,
                stavka.getMernaJedinica() == null ? null : stavka.getMernaJedinica().name());
        vrednosti.put(SQLiteHelper.KOLONA_ROK_TRAJANJA, stavka.getRokTrajanja());
        vrednosti.put(SQLiteHelper.KOLONA_BARKOD, stavka.getBarkod());
        vrednosti.put(SQLiteHelper.KOLONA_IZMENJENO, stavka.getIzmenjeno());
        vrednosti.put(SQLiteHelper.KOLONA_OBRISAN, stavka.isObrisan() ? 1 : 0);
        vrednosti.put(SQLiteHelper.KOLONA_SINHRONIZOVANO, sinhronizovano ? 1 : 0);
        return vrednosti;
    }

    // Logicko brisanje: red ostaje u tabeli dok se brisanje ne posalje u Firestore.
    public void obrisi(String korisnikId, String stavkaId, long vreme) {
        ContentValues vrednosti = new ContentValues();
        vrednosti.put(SQLiteHelper.KOLONA_OBRISAN, 1);
        vrednosti.put(SQLiteHelper.KOLONA_IZMENJENO, vreme);
        vrednosti.put(SQLiteHelper.KOLONA_SINHRONIZOVANO, 0);
        helper.getWritableDatabase().update(
                SQLiteHelper.TABELA_EVIDENCIJA,
                vrednosti,
                USLOV_STAVKA,
                new String[]{stavkaId, korisnikId});
    }

    public List<StavkaEvidencije> ucitaj(String korisnikId) {
        return ucitaj(korisnikId, SQLiteHelper.KOLONA_OBRISAN);
    }

    // Vraca i obrisane stavke, jer i brisanje mora da se posalje.
    public List<StavkaEvidencije> ucitajNeposlate(String korisnikId) {
        return ucitaj(korisnikId, SQLiteHelper.KOLONA_SINHRONIZOVANO);
    }

    // Stavke korisnika kod kojih je data kolona 0.
    private List<StavkaEvidencije> ucitaj(String korisnikId, String kolona) {
        List<StavkaEvidencije> stavke = new ArrayList<>();
        try (Cursor kursor = helper.getReadableDatabase().query(
                SQLiteHelper.TABELA_EVIDENCIJA,
                null,
                SQLiteHelper.KOLONA_KORISNIK_ID + " = ? AND " + kolona + " = 0",
                new String[]{korisnikId},
                null,
                null,
                SQLiteHelper.KOLONA_NAZIV + " COLLATE LOCALIZED")) {
            while (kursor.moveToNext()) {
                stavke.add(procitajRed(kursor));
            }
        }
        return stavke;
    }

    private StavkaEvidencije procitajRed(Cursor kursor) {
        StavkaEvidencije stavka = new StavkaEvidencije();
        stavka.setId(tekst(kursor, SQLiteHelper.KOLONA_ID));
        stavka.setNamirnicaId(tekst(kursor, SQLiteHelper.KOLONA_NAMIRNICA_ID));
        stavka.setNaziv(tekst(kursor, SQLiteHelper.KOLONA_NAZIV));
        stavka.setBrend(tekst(kursor, SQLiteHelper.KOLONA_BREND));
        int kolicina = kursor.getColumnIndexOrThrow(SQLiteHelper.KOLONA_KOLICINA);
        stavka.setKolicina(kursor.isNull(kolicina) ? null : kursor.getDouble(kolicina));
        String jedinica = tekst(kursor, SQLiteHelper.KOLONA_MERNA_JEDINICA);
        stavka.setMernaJedinica(jedinica == null ? null : MernaJedinica.valueOf(jedinica));
        stavka.setRokTrajanja(tekst(kursor, SQLiteHelper.KOLONA_ROK_TRAJANJA));
        stavka.setBarkod(tekst(kursor, SQLiteHelper.KOLONA_BARKOD));
        stavka.setIzmenjeno(kursor.getLong(
                kursor.getColumnIndexOrThrow(SQLiteHelper.KOLONA_IZMENJENO)));
        stavka.setObrisan(kursor.getLong(
                kursor.getColumnIndexOrThrow(SQLiteHelper.KOLONA_OBRISAN)) == 1);
        return stavka;
    }

    private String tekst(Cursor kursor, String kolona) {
        return kursor.getString(kursor.getColumnIndexOrThrow(kolona));
    }
}