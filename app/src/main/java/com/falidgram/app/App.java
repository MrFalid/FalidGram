package com.falidgram.app;

import android.content.Context;
import android.content.SharedPreferences;

public class App extends android.app.Application {

    public static final String VERSION = com.falidgram.app.BuildConfig.VERSION_NAME;

    /** Способ подключения: демо-интерфейс или реальный Telegram API. */
    public static final int MODE_NONE = 0;
    public static final int MODE_DEMO = 1;
    public static final int MODE_API = 2;

    private static SharedPreferences sp;
    private static Context appContext;

    /** Резервное значение версии (если Application ещё не создан). */
    public static String version() {
        return com.falidgram.app.BuildConfig.VERSION_NAME;
    }

    public static Context ctx() { return appContext; }

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        sp = getSharedPreferences("falidgram", Context.MODE_PRIVATE);
    }

    public static SharedPreferences prefs() {
        return sp;
    }

    // ---- состояние сессии ----

    public static boolean isLoggedIn() {
        return mode() != MODE_NONE;
    }

    public static int mode() {
        if (!sp.getBoolean("logged_in", false)) return MODE_NONE;
        return sp.getInt("mode", MODE_DEMO);
    }

    public static boolean isApiMode() {
        return mode() == MODE_API;
    }

    public static void login(String phone, String name, int mode) {
        sp.edit()
                .putBoolean("logged_in", true)
                .putString("phone", phone)
                .putString("name", name)
                .putInt("mode", mode)
                .apply();
    }

    public static void logout() {
        sp.edit().clear().apply();
        ChatStore.reset();
    }

    public static String userName() {
        return sp.getString("name", "Falid");
    }

    public static String userPhone() {
        return sp.getString("phone", "+0 000 000 00 00");
    }

    public static boolean isNight() {
        return sp.getBoolean("night_mode", false);
    }

    public static void setNight(boolean night) {
        sp.edit().putBoolean("night_mode", night).apply();
    }
}
