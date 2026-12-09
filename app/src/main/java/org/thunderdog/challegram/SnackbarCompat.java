package org.thunderdog.challegram;

import android.view.View;
import android.widget.Toast;

/** Small helper so every screen shows messages in the same way. */
public final class SnackbarCompat {
    private SnackbarCompat() {}

    public static void show(View anchor, String text) {
        if (anchor == null || text == null) return;
        Toast.makeText(anchor.getContext(), text, Toast.LENGTH_SHORT).show();
    }
}
