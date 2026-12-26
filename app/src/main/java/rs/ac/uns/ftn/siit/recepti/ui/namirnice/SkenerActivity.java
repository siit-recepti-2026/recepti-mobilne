package rs.ac.uns.ftn.siit.recepti.ui.namirnice;

import android.os.Bundle;

import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

// Ekran biblioteke za skeniranje, sa nasim nacinom citanja koda.
public class SkenerActivity extends CaptureActivity {

    private DecoratedBarcodeView prikaz;

    @Override
    protected DecoratedBarcodeView initializeContent() {
        prikaz = super.initializeContent();
        return prikaz;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prikaz.setDecoderFactory(ProverenDekoder::new);
    }
}