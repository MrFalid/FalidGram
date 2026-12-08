package com.falidgram.app.tg;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Локальное хранилище токена/сессии. Данные лежат в private SharedPreferences
 * приложения (доступны только самому FalidGram — на незарутенном устройстве
 * другие приложения их прочитать не могут) и никогда не отправляются на сторонние
 * серверы: единственный адрес, куда идут запросы — api.telegram.org.
 */
public class SecurePrefs {

    private final SharedPreferences sp;

    public SecurePrefs(Context ctx, String name) {
        sp = ctx.getSharedPreferences(name, Context.MODE_PRIVATE);
    }

    public void put(String key, String value) {
        sp.edit().putString(key, value).apply();
    }

    public String get(String key, String def) {
        return sp.getString(key, def);
    }

    public void remove(String key) {
        sp.edit().remove(key).apply();
    }

    /** Маскирует токен для отображения в UI: 123456:ABC...XYZ */
    public static String mask(String token) {
        if (token == null || token.length() < 12) return "••••••";
        return token.substring(0, 6) + ":" + "•".repeat(Math.min(18, token.length() - 10))
                + token.substring(token.length() - 4);
    }
}
