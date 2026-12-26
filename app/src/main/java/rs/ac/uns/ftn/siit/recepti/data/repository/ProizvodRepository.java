package rs.ac.uns.ftn.siit.recepti.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;

import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import rs.ac.uns.ftn.siit.recepti.data.model.SkeniranProizvod;
import rs.ac.uns.ftn.siit.recepti.data.model.SkeniranProizvod.Ishod;
import rs.ac.uns.ftn.siit.recepti.data.model.enums.MernaJedinica;
import rs.ac.uns.ftn.siit.recepti.data.remote.OdgovorProizvoda;
import rs.ac.uns.ftn.siit.recepti.data.remote.OpenFoodFactsApi;

// Podaci o proizvodu po bar-kodu, sa servisa Open Food Facts.
public class ProizvodRepository {

    private static final String OZNAKA = "ProizvodRepository";
    private static final int HTTP_NE_POSTOJI = 404;
    private static final int MAX_BREND = 100;

    private static ProizvodRepository instanca;

    private final OpenFoodFactsApi api = new Retrofit.Builder()
            .baseUrl(OpenFoodFactsApi.ADRESA)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFoodFactsApi.class);

    private ProizvodRepository() {
    }

    public static synchronized ProizvodRepository getInstance() {
        if (instanca == null) {
            instanca = new ProizvodRepository();
        }
        return instanca;
    }

    // Uvek vraca proizvod sa bar-kodom, a ishod govori da li su nadjeni i ostali podaci.
    public void pronadji(String barkod, Consumer<SkeniranProizvod> gotovo) {
        api.getProizvod(barkod).enqueue(new Callback<OdgovorProizvoda>() {
            @Override
            public void onResponse(@NonNull Call<OdgovorProizvoda> poziv,
                                   @NonNull Response<OdgovorProizvoda> odgovor) {
                OdgovorProizvoda telo = odgovor.body();
                if (odgovor.isSuccessful() && telo != null && telo.proizvod != null) {
                    gotovo.accept(uProizvod(barkod, telo.proizvod));
                } else if (odgovor.isSuccessful() || odgovor.code() == HTTP_NE_POSTOJI) {
                    gotovo.accept(new SkeniranProizvod(barkod, Ishod.NIJE_PRONADJEN));
                } else {
                    Log.w(OZNAKA, "Servis je vratio " + odgovor.code());
                    gotovo.accept(new SkeniranProizvod(barkod, Ishod.GRESKA));
                }
            }

            @Override
            public void onFailure(@NonNull Call<OdgovorProizvoda> poziv, @NonNull Throwable greska) {
                Log.w(OZNAKA, "Servis nije dostupan", greska);
                gotovo.accept(new SkeniranProizvod(barkod, Ishod.GRESKA));
            }
        });
    }

    static SkeniranProizvod uProizvod(String barkod, OdgovorProizvoda.Proizvod podaci) {
        SkeniranProizvod proizvod = new SkeniranProizvod(barkod, Ishod.PRONADJEN);
        String srpski = uredjen(podaci.nazivSrpski);
        proizvod.setNaziv(srpski != null ? srpski : uredjen(podaci.naziv));
        if (podaci.brendovi != null) {
            String brend = uredjen(podaci.brendovi.split(",", 2)[0]);
            proizvod.setBrend(brend != null && brend.length() > MAX_BREND
                    ? brend.substring(0, MAX_BREND) : brend);
        }
        postaviPakovanje(proizvod, podaci.kolicina, podaci.jedinica);
        return proizvod;
    }

    // Servis salje samo grame i mililitre, a od 1000 je preglednije u kilogramima i litrima.
    private static void postaviPakovanje(SkeniranProizvod proizvod, String kolicina, String jedinica) {
        double broj;
        try {
            broj = kolicina == null ? 0 : Double.parseDouble(kolicina);
        } catch (NumberFormatException e) {
            return;
        }
        if (broj <= 0) {
            return;
        }
        boolean veliko = broj >= 1000;
        if ("g".equals(jedinica)) {
            proizvod.setPakovanje(veliko ? broj / 1000 : broj,
                    veliko ? MernaJedinica.KILOGRAM : MernaJedinica.GRAM);
        } else if ("ml".equals(jedinica)) {
            proizvod.setPakovanje(veliko ? broj / 1000 : broj,
                    veliko ? MernaJedinica.LITAR : MernaJedinica.MILILITAR);
        }
    }

    // Prazan tekst se racuna kao da podatka nema.
    private static String uredjen(String tekst) {
        return tekst == null || tekst.trim().isEmpty() ? null : tekst.trim();
    }
}