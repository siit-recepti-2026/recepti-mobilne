package rs.ac.uns.ftn.siit.recepti.data.remote;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;

// Servis Open Food Facts. Retrofit sam pravi kod koji salje zahtev.
public interface OpenFoodFactsApi {

    String ADRESA = "https://world.openfoodfacts.org/";

    // Servis trazi da se aplikacija predstavi u zaglavlju User-Agent
    @Headers("User-Agent: ReceptiFTN/1.0 (https://github.com/siit-recepti-2026/recepti-mobilne)")
    @GET("api/v2/product/{barkod}?fields=product_name,product_name_sr,brands,product_quantity,product_quantity_unit")
    Call<OdgovorProizvoda> getProizvod(@Path("barkod") String barkod);
}