package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.journeyapps.barcodescanner.Decoder;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// Cita bar-kod sa slike kamere. Sa mutne slike moze da se procita pogresan broj,
// pa se kod prihvata tek kada se isti procita vise puta zaredom.
class ProverenDekoder extends Decoder {

    // Kodovi koji se nalaze na pakovanjima hrane
    private static final List<BarcodeFormat> VRSTE = Arrays.asList(
            BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A);
    private static final int POTREBNO_CITANJA = 5;

    private String poslednji;
    private int uzastopnih;

    ProverenDekoder(Map<DecodeHintType, ?> podesavanja) {
        super(napraviCitac(podesavanja));
    }

    private static MultiFormatReader napraviCitac(Map<DecodeHintType, ?> podesavanja) {
        Map<DecodeHintType, Object> sva = new EnumMap<>(DecodeHintType.class);
        sva.putAll(podesavanja);
        sva.put(DecodeHintType.POSSIBLE_FORMATS, VRSTE);
        MultiFormatReader citac = new MultiFormatReader();
        citac.setHints(sva);
        return citac;
    }

    // Poziva se za svaku sliku sa kamere. Kad vrati null, skener nastavlja sa sledecom.
    @Override
    protected Result decode(BinaryBitmap slika) {
        Result rezultat = super.decode(slika);
        if (rezultat == null) {
            return null;
        }
        uzastopnih = rezultat.getText().equals(poslednji) ? uzastopnih + 1 : 1;
        poslednji = rezultat.getText();
        return uzastopnih >= POTREBNO_CITANJA ? rezultat : null;
    }
}