package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rs.ac.uns.ftn.siit.recepti.data.model.Lokacija;
import rs.ac.uns.ftn.siit.recepti.util.Callback;
import rs.ac.uns.ftn.siit.recepti.util.Latinica;

// Pretraga mesta po nazivu preko ugradjenog Android Geocoder-a: besplatno i bez API kljuca.
// Daje i koordinate, koje koristi mapa recepata.
public class LokacijaRepository {

    private static final String TAG = "LokacijaRepository";
    private static final int MAX_POGODAKA = 5;
    private static final int MAX_TEKST = 100;
    private static final Locale SRPSKI_LATINICA = Locale.forLanguageTag("sr-Latn-RS");

    private static LokacijaRepository instanca;

    private final ExecutorService pozadina = Executors.newSingleThreadExecutor();
    private final Handler glavnaNit = new Handler(Looper.getMainLooper());

    private LokacijaRepository() {
    }

    public static synchronized LokacijaRepository getInstance() {
        if (instanca == null) {
            instanca = new LokacijaRepository();
        }
        return instanca;
    }

    // Neki uredjaji nemaju servis za Geocoder; tada se region unosi samo tekstom.
    public boolean pretragaDostupna() {
        return Geocoder.isPresent();
    }

    public void pretrazi(Context context, String upit, Callback<List<Lokacija>> callback) {
        Geocoder geocoder = new Geocoder(context.getApplicationContext(), SRPSKI_LATINICA);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(upit, MAX_POGODAKA, new Geocoder.GeocodeListener() {
                @Override
                public void onGeocode(List<Address> adrese) {
                    glavnaNit.post(() -> callback.uspeh(uLokacije(adrese)));
                }

                @Override
                public void onError(@Nullable String poruka) {
                    Log.w(TAG, "Pretraga mesta nije uspela: " + poruka);
                    glavnaNit.post(() -> callback.greska(new IOException(poruka)));
                }
            });
            return;
        }
        pozadina.execute(() -> {
            try {
                @SuppressWarnings("deprecation")
                List<Address> adrese = geocoder.getFromLocationName(upit, MAX_POGODAKA);
                glavnaNit.post(() -> callback.uspeh(uLokacije(adrese)));
            } catch (IOException | IllegalArgumentException e) {
                Log.w(TAG, "Pretraga mesta nije uspela", e);
                glavnaNit.post(() -> callback.greska(e));
            }
        });
    }

    private static List<Lokacija> uLokacije(@Nullable List<Address> adrese) {
        // Isto mesto zna da dodje vise puta, sa malo drugacijim koordinatama
        Map<String, Lokacija> jedinstvene = new LinkedHashMap<>();
        if (adrese != null) {
            for (Address a : adrese) {
                String grad = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea();
                Lokacija l = new Lokacija(skrati(a.getCountryName()), skrati(a.getAdminArea()), skrati(grad),
                        a.hasLatitude() ? a.getLatitude() : null, a.hasLongitude() ? a.getLongitude() : null);
                String kljuc = l.getGrad() + "|" + l.getRegion() + "|" + l.getDrzava();
                if (!jedinstvene.containsKey(kljuc) && (l.getGrad() != null || l.getRegion() != null
                        || l.getDrzava() != null)) {
                    jedinstvene.put(kljuc, l);
                }
            }
        }
        return new ArrayList<>(jedinstvene.values());
    }

    @Nullable
    private static String skrati(@Nullable String tekst) {
        if (tekst == null || tekst.trim().isEmpty()) {
            return null;
        }
        String t = Latinica.uLatinicu(tekst.trim());
        return t.length() > MAX_TEKST ? t.substring(0, MAX_TEKST) : t;
    }
}
