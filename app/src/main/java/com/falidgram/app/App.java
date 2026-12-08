package com.falidgram.app;

import android.content.Context;
import android.content.SharedPreferences;

public class App extends android.app.Application {

    public static final String VERSION = "0.0.1";

    private static SharedPreferences sp;

    @Override
    public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("falidgram", Context.MODE_PRIVATE);
    }

    public static SharedPreferences prefs() {
        return sp;
    }

    // ---- состояние сессии (демо-логика, без реального MTProto) ----
    public static boolean isLoggedIn() {
        return sp.getBoolean("logged_in", false);
    }

    public static void login(String phone, String name) {
        sp.edit()
                .putBoolean("logged_in", true)
                .putString("phone", phone)
                .putString("name", name)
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
