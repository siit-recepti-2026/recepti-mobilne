package rs.ac.uns.ftn.siit.recepti.util;

import android.view.KeyEvent;

import androidx.annotation.Nullable;

public final class Tastatura {

    private Tastatura() {
    }

    // Enter sa fizicke tastature (tablet sa tastaturom) ne salje akciju sa ekranske tastature
    public static boolean jeEnter(@Nullable KeyEvent dogadjaj) {
        return dogadjaj != null && dogadjaj.getKeyCode() == KeyEvent.KEYCODE_ENTER
                && dogadjaj.getAction() == KeyEvent.ACTION_DOWN;
    }
}
