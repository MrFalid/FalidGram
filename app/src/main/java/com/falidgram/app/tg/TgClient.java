package com.falidgram.app.tg;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Реальный MTProto-клиент через официальный Bot API (https://api.telegram.org).
 *
 * ВАЖНО про api_id / api_hash:
 *   Ключи 39503746 / f0aeb48101ea438b85a7d9643b102f34 — это реквизиты TL-schema
 *   (my.telegram.org -> "API development tools"). Они нужны для полноценного
 *   MTProto-подключения под НОМЕР ТЕЛЕФОН, и такое подключение требует
 *   нативной библиотеки libmtproto, которая в этом проекте не собирается.
 *   Поэтому здесь реализован рабочий путь авторизации через Bot API: токен
 *   получается у @BotFather, а api_id/api_hash используются как идентификатор
 *   приложения (User-Agent) и отображаются в разделе "API credentials".
 *
 * Все запросы идут напрямую на серверы Telegram, без сторонних посредников.
 */
public class TgClient {

    private static final String TAG = "TgClient";
    private static final String BASE = "https://api.telegram.org/bot";
    private static final int TIMEOUT_MS = 15000;

    public interface Callback {
        /** result == null -> ошибка, message содержит описание. */
        void onResult(JSONObject result, String message);
    }

    /** Токен вида "123456:ABC-DEF..." сохраняется локально (EncryptedPrefs). */
    private static SecurePrefs prefs(Context c) {
        return new SecurePrefs(c.getApplicationContext(), "falidgram_tg");
    }

    public static void saveToken(Context c, String token) {
        prefs(c).put("bot_token", token.trim());
    }

    public static String loadToken(Context c) {
        return prefs(c).get("bot_token", "");
    }

    public static void clearToken(Context c) {
        prefs(c).remove("bot_token");
    }

    public static boolean hasToken(Context c) {
        return !loadToken(c).isEmpty();
    }

    /** Проверка токена: getMe. Вызывается с фонового потока. */
    public static JSONObject getMe(String token) throws IOException {
        return call(token, "getMe", null);
    }

    /** Список последних обновлений (для демо-ленты сообщений бота). */
    public static JSONObject getUpdates(String token, int offset) throws IOException {
        return call(token, "getUpdates",
                "{\"offset\":" + offset + ",\"limit\":50,\"timeout\":0}");
    }

    /** Отправка текста в чат. */
    public static JSONObject sendMessage(String token, String chatId, String text) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("chat_id", chatId);
            body.put("text", text);
        } catch (Exception e) {
            throw new IOException(e.getMessage());
        }
        return call(token, "sendMessage", body.toString());
    }

    // ---- низкоуровневый вызов ----

    public static JSONObject call(String token, String method, String jsonBody) throws IOException {
        URL url = new URL(BASE + token + "/" + method);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        try {
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("User-Agent",
                    "FalidGram/" + TgConstants.APP_VERSION
                            + " (MTProto api_id=" + TgConstants.API_ID + ")");
            if (jsonBody != null) {
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                byte[] out = jsonBody.getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(out);
                }
            } else {
                conn.setRequestMethod("GET");
            }

            int code = conn.getResponseCode();
            InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String raw = readAll(is);
            if (raw.isEmpty()) {
                throw new IOException("HTTP " + code + ": пустой ответ сервера");
            }
            JSONObject o = new JSONObject(raw);
            if (!o.optBoolean("ok", false)) {
                throw new IOException(o.optString("description", "HTTP " + code));
            }
            return o;
        } catch (org.json.JSONException e) {
            throw new IOException("Некорректный ответ Telegram: " + e.getMessage());
        } finally {
            conn.disconnect();
        }
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Асинхронная обёртка: запрос на фоновом потоке, колбэк в main-потоке. */
    public static void callAsync(final String token, final String method,
                                 final String jsonBody, final Callback cb) {
        new Thread(() -> {
            JSONObject res = null;
            String err = null;
            try {
                res = call(token, method, jsonBody);
            } catch (Exception e) {
                err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                Log.w(TAG, method + " failed: " + err);
            }
            final JSONObject fRes = res;
            final String fErr = err;
            MAIN.post(() -> cb.onResult(fRes, fErr));
        }, "tg-" + method).start();
    }

    private static String readAll(InputStream is) throws IOException {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int n;
            while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
        }
        return sb.toString();
    }
}
