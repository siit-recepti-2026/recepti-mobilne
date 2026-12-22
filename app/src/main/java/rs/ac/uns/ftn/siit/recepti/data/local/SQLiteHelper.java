package rs.ac.uns.ftn.siit.recepti.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class SQLiteHelper extends SQLiteOpenHelper {

    private static final String NAZIV_BAZE = "recepti.db";
    private static final int VERZIJA_BAZE = 1;

    static final String TABELA_EVIDENCIJA = "evidencija";
    static final String KOLONA_ID = "id";
    static final String KOLONA_KORISNIK_ID = "korisnik_id";
    static final String KOLONA_NAMIRNICA_ID = "namirnica_id";
    static final String KOLONA_NAZIV = "naziv";
    static final String KOLONA_BREND = "brend";
    static final String KOLONA_KOLICINA = "kolicina";
    static final String KOLONA_MERNA_JEDINICA = "merna_jedinica";
    static final String KOLONA_ROK_TRAJANJA = "rok_trajanja";
    static final String KOLONA_BARKOD = "barkod";
    static final String KOLONA_IZMENJENO = "izmenjeno";
    static final String KOLONA_OBRISAN = "obrisan";
    static final String KOLONA_SINHRONIZOVANO = "sinhronizovano";

    private static final String KREIRAJ_EVIDENCIJU =
            "CREATE TABLE " + TABELA_EVIDENCIJA + " ("
                    + KOLONA_ID + " TEXT PRIMARY KEY, "
                    + KOLONA_KORISNIK_ID + " TEXT NOT NULL, "
                    + KOLONA_NAMIRNICA_ID + " TEXT, "
                    + KOLONA_NAZIV + " TEXT NOT NULL, "
                    + KOLONA_BREND + " TEXT, "
                    + KOLONA_KOLICINA + " REAL, "
                    + KOLONA_MERNA_JEDINICA + " TEXT, "
                    + KOLONA_ROK_TRAJANJA + " TEXT, "
                    + KOLONA_BARKOD + " TEXT, "
                    + KOLONA_IZMENJENO + " INTEGER NOT NULL, "
                    + KOLONA_OBRISAN + " INTEGER NOT NULL DEFAULT 0, "
                    + KOLONA_SINHRONIZOVANO + " INTEGER NOT NULL DEFAULT 0)";

    public SQLiteHelper(Context context) {
        super(context, NAZIV_BAZE, null, VERZIJA_BAZE);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(KREIRAJ_EVIDENCIJU);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int staraVerzija, int novaVerzija) {
        // Kad se tabela promeni: povecati VERZIJA_BAZE i ovde dodati ALTER TABLE.
        // Tabela se ne brise, jer bi se izgubile stavke koje jos nisu poslate u Firestore.
    }
}