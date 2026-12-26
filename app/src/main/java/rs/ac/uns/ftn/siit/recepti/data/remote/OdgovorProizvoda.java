package rs.ac.uns.ftn.siit.recepti.data.remote;

import com.google.gson.annotations.SerializedName;

// Odgovor servisa Open Food Facts, samo polja koja koristimo. Svako od njih moze da nedostaje.
public class OdgovorProizvoda {

    @SerializedName("product")
    public Proizvod proizvod;

    public static class Proizvod {

        @SerializedName("product_name_sr")
        public String nazivSrpski;

        @SerializedName("product_name")
        public String naziv;

        // Moze da ih bude vise, odvojenih zarezom
        @SerializedName("brands")
        public String brendovi;

        // Tekst, jer servis salje i 400 i "400"
        @SerializedName("product_quantity")
        public String kolicina;

        // "g" ili "ml"
        @SerializedName("product_quantity_unit")
        public String jedinica;
    }
}