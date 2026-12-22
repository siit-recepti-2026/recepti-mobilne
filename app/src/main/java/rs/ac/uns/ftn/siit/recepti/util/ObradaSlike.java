package rs.ac.uns.ftn.siit.recepti.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

// Pravi novu JPEG sliku samo od piksela, pa EXIF i GPS podaci originala ne idu u bazu.
public final class ObradaSlike {

    public static final int MAX_STRANA = 1024;
    public static final int MAX_STRANA_MALA = 300;

    private static final int KVALITET = 75;
    private static final int KVALITET_MALA = 70;
    private static final int MIN_KVALITET = 40;
    // Base64 je za trecinu veci, pa dokument ostaje ispod granice iz firestore.rules
    private static final int MAX_BAJTOVA = 600_000;

    public static class Rezultat {
        public final byte[] velika;
        public final byte[] mala;
        public final int sirina;
        public final int visina;
        public final int malaSirina;
        public final int malaVisina;

        Rezultat(byte[] velika, byte[] mala, Bitmap velikaSlika, Bitmap malaSlika) {
            this.velika = velika;
            this.mala = mala;
            this.sirina = velikaSlika.getWidth();
            this.visina = velikaSlika.getHeight();
            this.malaSirina = malaSlika.getWidth();
            this.malaVisina = malaSlika.getHeight();
        }
    }

    private ObradaSlike() {
    }

    // Poziva se van glavne niti.
    public static Rezultat obradi(Context context, Uri uri) throws IOException {
        ContentResolver resolver = context.getContentResolver();

        BitmapFactory.Options granice = new BitmapFactory.Options();
        granice.inJustDecodeBounds = true;
        try (InputStream ulaz = resolver.openInputStream(uri)) {
            BitmapFactory.decodeStream(ulaz, null, granice);
        }
        if (granice.outWidth <= 0 || granice.outHeight <= 0) {
            throw new IOException("Izabrani fajl nije slika");
        }

        // Ucitava se vec umanjena slika, da velika fotografija ne izazove OutOfMemoryError
        BitmapFactory.Options opcije = new BitmapFactory.Options();
        opcije.inSampleSize = inSampleSize(granice.outWidth, granice.outHeight, MAX_STRANA);
        Bitmap ucitana;
        try (InputStream ulaz = resolver.openInputStream(uri)) {
            ucitana = BitmapFactory.decodeStream(ulaz, null, opcije);
        }
        if (ucitana == null) {
            throw new IOException("Slika ne moze da se ucita");
        }

        Bitmap velika = smanji(okreni(ucitana, orijentacija(resolver, uri)), MAX_STRANA);
        Bitmap mala = smanji(velika, MAX_STRANA_MALA);
        return new Rezultat(uJpeg(velika, KVALITET), uJpeg(mala, KVALITET_MALA), velika, mala);
    }

    private static int inSampleSize(int sirina, int visina, int cilj) {
        int duza = Math.max(sirina, visina);
        int uzorak = 1;
        while (duza / (uzorak * 2) >= cilj) {
            uzorak *= 2;
        }
        return uzorak;
    }

    private static int orijentacija(ContentResolver resolver, Uri uri) {
        try (InputStream ulaz = resolver.openInputStream(uri)) {
            return new ExifInterface(ulaz).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException e) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    // Telefon cesto snimi sliku bocno i samo u EXIF zapise kako je treba okrenuti.
    private static Bitmap okreni(Bitmap slika, int orijentacija) {
        Matrix matrica = new Matrix();
        switch (orijentacija) {
            case ExifInterface.ORIENTATION_ROTATE_90: matrica.postRotate(90); break;
            case ExifInterface.ORIENTATION_ROTATE_180: matrica.postRotate(180); break;
            case ExifInterface.ORIENTATION_ROTATE_270: matrica.postRotate(270); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrica.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrica.postScale(1, -1); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: matrica.postRotate(90); matrica.postScale(-1, 1); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: matrica.postRotate(270); matrica.postScale(-1, 1); break;
            default: return slika;
        }
        return Bitmap.createBitmap(slika, 0, 0, slika.getWidth(), slika.getHeight(), matrica, true);
    }

    private static Bitmap smanji(Bitmap slika, int maxStrana) {
        int duza = Math.max(slika.getWidth(), slika.getHeight());
        if (duza <= maxStrana) {
            return slika;
        }
        float faktor = (float) maxStrana / duza;
        return Bitmap.createScaledBitmap(slika,
                Math.round(slika.getWidth() * faktor), Math.round(slika.getHeight() * faktor), true);
    }

    private static byte[] uJpeg(Bitmap slika, int pocetniKvalitet) {
        // JPEG nema providnost; bez bele pozadine providni delovi PNG-a postaju crni
        if (slika.hasAlpha()) {
            Bitmap bezProvidnosti = Bitmap.createBitmap(slika.getWidth(), slika.getHeight(), Bitmap.Config.RGB_565);
            Canvas platno = new Canvas(bezProvidnosti);
            platno.drawColor(Color.WHITE);
            platno.drawBitmap(slika, 0, 0, null);
            slika = bezProvidnosti;
        }
        int kvalitet = pocetniKvalitet;
        byte[] bajtovi;
        do {
            ByteArrayOutputStream izlaz = new ByteArrayOutputStream();
            slika.compress(Bitmap.CompressFormat.JPEG, kvalitet, izlaz);
            bajtovi = izlaz.toByteArray();
            kvalitet -= 15;
        } while (bajtovi.length > MAX_BAJTOVA && kvalitet >= MIN_KVALITET);
        return bajtovi;
    }
}
