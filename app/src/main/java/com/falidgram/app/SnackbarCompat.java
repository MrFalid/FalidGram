package com.falidgram.app;

import android.view.View;
import com.google.android.material.snackbar.Snackbar;

public final class SnackbarCompat {
    private SnackbarCompat() {}

    public static void showShort(View anchor, String text) {
        Snackbar.make(anchor, text, Snackbar.LENGTH_SHORT).show();
    }
}
