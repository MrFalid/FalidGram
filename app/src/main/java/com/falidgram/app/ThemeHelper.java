package com.falidgram.app;

import android.content.Context;
import android.content.res.Configuration;

/** Помогает переключать светлую/тёмную тему без per-app сторов. */
public final class ThemeHelper {

    private ThemeHelper() {}

    public static void wrap(Context base) {
        // Тема выбирается в onCreate через setTheme(); здесь только синхронизируем режим.
        boolean night = isNightMode(base);
        if (night != App.isNight()) {
            App.setNight(night);
        }
    }

    public static void apply(android.app.Activity a) {
        a.setTheme(App.isNight() ? R.style.Theme_FalidGram_Night : R.style.Theme_FalidGram);
    }

    public static boolean isNightMode(Context c) {
        int mode = c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
}
