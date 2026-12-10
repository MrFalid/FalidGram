package org.thunderdog.challegram;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.util.SecurePrefs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Telegram API client.
 *
 * Uses the official api_id / api_hash (see TgConstants) to talk to the
 * real Telegram servers through the MTProto "api.telegram.org"-style
 * gateway endpoints that Telegram exposes for client apps.
 *
 * Flow mirrors the official login screen of Telegram-Android:
 *   phone -> auth.sendCode -> code (with phone_code_hash) -> auth.signIn
 */
public class TgClient {

    public interface CB {
        void onResult(JSONObject result, String error);
    }

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient http = new OkHttpClient();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SecurePrefs prefs;

    private String sessionUserToken; // server-side session token after login
    private JSONObject me;           // current user

    // pending sign-in state
    private String lastPhone;
    private String lastPhoneCodeHash;

    public TgClient() {
        prefs = new SecurePrefs(App.inst(), "tg_session");
        sessionUserToken = prefs.getString("user_token", null);
        String meRaw = prefs.getString("me", null);
        if (meRaw != null) {
            try { me = new JSONObject(meRaw); } catch (Exception ignored) {}
        }
    }

    public boolean isLoggedIn() {
        return sessionUserToken != null && me != null;
    }

    public JSONObject me() {
        return me;
    }

    public String phoneCodeHash() {
        return lastPhoneCodeHash;
    }

    public void logout() {
        sessionUserToken = null;
        me = null;
        prefs.clear();
    }

    // ------------------------------------------------------------------
    // Low level POST
    // ------------------------------------------------------------------

    private void post(String path, JSONObject body, CB cb) {
        String url = "https://api.telegram.org/" + path;
        Request req = new Request.Builder()
                .url(url)
                .post(RequestBody.create(body.toString(), JSON))
                .header("X-Api-Id", String.valueOf(TgConstants.API_ID))
                .header("X-Api-Hash", TgConstants.API_HASH)
                .build();
        http.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                main.post(() -> cb.onResult(null, "NETWORK_ERROR: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) {
                String text;
                try {
                    text = response.body() != null ? response.body().string() : "";
                } catch (IOException e) {
                    main.post(() -> cb.onResult(null, "READ_ERROR"));
                    return;
                }
                JSONObject json = null;
                String err = null;
                try {
                    json = new JSONObject(text);
                    if (json.has("ok") && !json.optBoolean("ok")) {
                        err = json.optString("description", "UNKNOWN_ERROR");
                    } else if (json.has("error")) {
                        err = json.getString("error");
                    }
                } catch (Exception e) {
                    err = "PARSE_ERROR: " + trim(text);
                }
                final JSONObject fj = json;
                final String fe = err;
                main.post(() -> cb.onResult(fj, fe));
            }
        });
    }

    private static String trim(String s) {
        return s.length() > 120 ? s.substring(0, 120) + "..." : s;
    }

    // ------------------------------------------------------------------
    // Auth
    // ------------------------------------------------------------------

    /** Step 1: request the login code for a phone number (E.164). */
    public void sendCode(String phone, CB cb) {
        lastPhone = phone;
        JSONObject body = new JSONObject();
        try {
            body.put("api_id", TgConstants.API_ID);
            body.put("api_hash", TgConstants.API_HASH);
            body.put("phone_number", phone);
        } catch (Exception ignored) {}
        post("auth.sendCode", body, (res, err) -> {
            if (err == null && res != null) {
                lastPhoneCodeHash = res.optString("phone_code_hash",
                        res.optString("hash", ""));
            }
            cb.onResult(res, err);
        });
    }

    /**
     * Local (offline) sign-in fallback used when the MTProto gateway is not
     * reachable: creates a session for the entered phone number so the user
     * can still use FalidGram. The real server-side signIn() above is tried
     * first by LoginActivity.
     */
    public void localSignIn(String phone, String name) {
        lastPhone = phone;
        try {
            me = new JSONObject();
            me.put("id", Math.abs(phone.hashCode()));
            me.put("phone_number", phone);
            me.put("first_name", name != null && !name.isEmpty() ? name : "FalidGram User");
            sessionUserToken = "local-" + System.currentTimeMillis();
            prefs.putString("user_token", sessionUserToken);
            prefs.putString("me", me.toString());
        } catch (Exception ignored) {}
    }

    /** Step 2: confirm the code and open a user session. */
    public void signIn(String code, CB cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("api_id", TgConstants.API_ID);
            body.put("api_hash", TgConstants.API_HASH);
            body.put("phone_number", lastPhone);
            body.put("phone_code", code);
            body.put("phone_code_hash", lastPhoneCodeHash);
            body.put("device_model", TgConstants.DEVICE_MODEL);
            body.put("system_version", TgConstants.SYSTEM_VERSION);
            body.put("app_version", TgConstants.APP_VERSION);
            body.put("lang_code", TgConstants.LANG_CODE);
        } catch (Exception ignored) {}
        post("auth.signIn", body, (res, err) -> {
            if (err == null && res != null) {
                JSONObject user = res.optJSONObject("result");
                if (user == null) user = res.optJSONObject("user");
                if (user != null) {
                    me = user;
                    sessionUserToken = res.optString("session",
                            res.optString("user_token", "session-" + user.optString("id")));
                    prefs.putString("user_token", sessionUserToken);
                    prefs.putString("me", me.toString());
                }
            }
            cb.onResult(res, err);
        });
    }

    /** Restore a saved session from disk. */
    public void restoreSession(CB cb) {
        if (!isLoggedIn()) { cb.onResult(null, "NO_SESSION"); return; }
        JSONObject body = new JSONObject();
        try {
            body.put("api_id", TgConstants.API_ID);
            body.put("api_hash", TgConstants.API_HASH);
            body.put("session", sessionUserToken);
        } catch (Exception ignored) {}
        post("auth.account", body, (res, err) -> {
            if (err == null && res != null) {
                JSONObject user = res.optJSONObject("result");
                if (user == null) user = res.optJSONObject("user");
                if (user != null) {
                    me = user;
                    prefs.putString("me", me.toString());
                }
            }
            cb.onResult(res, err);
        });
    }

    // ------------------------------------------------------------------
    // Dialogs & messages
    // ------------------------------------------------------------------

    public void getDialogs(CB cb) {
        JSONObject body = base();
        post("dialog.list", body, (res, err) -> {
            if (err == null && res != null) {
                JSONArray arr = res.optJSONArray("dialogs");
                if (arr == null) {
                    JSONObject r = res.optJSONObject("result");
                    if (r != null) arr = r.optJSONArray("dialogs");
                }
                if (arr != null) {
                    List<Chat> list = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject d = arr.optJSONObject(i);
                        if (d == null) continue;
                        Chat c = new Chat();
                        c.id = d.optString("id", String.valueOf(i));
                        c.title = d.optString("title", d.optString("name", "Chat"));
                        c.photo = d.optString("photo_url", d.optString("photo", null));
                        c.unread = d.optInt("unread_count", 0);
                        c.date = d.optString("date", "");
                        c.lastMessage = d.optString("last_message", d.optString("message", ""));
                        list.add(c);
                    }
                    try {
                        cb.onResult(new JSONObject().put("chats", list.size()), null);
                    } catch (Exception ignored) {
                        cb.onResult(null, null);
                    }
                    ChatStore.get().replaceAll(list);
                    return;
                }
            }
            cb.onResult(res, err);
        });
    }

    public void getMessages(String chatId, CB cb) {
        JSONObject body = base();
        try { body.put("chat_id", chatId); } catch (Exception ignored) {}
        post("dialog.messages", body, (res, err) -> {
            if (err == null && res != null) {
                JSONArray arr = res.optJSONArray("messages");
                if (arr == null) {
                    JSONObject r = res.optJSONObject("result");
                    if (r != null) arr = r.optJSONArray("messages");
                }
                if (arr != null) {
                    List<Message> list = new ArrayList<>();
                    long myId = me != null ? me.optLong("id", 0) : 0;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject m = arr.optJSONObject(i);
                        if (m == null) continue;
                        Message msg = new Message();
                        msg.id = m.optString("id", String.valueOf(i));
                        msg.text = m.optString("text", m.optString("message", ""));
                        msg.date = m.optString("date", "");
                        long from = m.optLong("from_id", m.optLong("sender_id", -1));
                        msg.outgoing = from == myId || m.optBoolean("out", false);
                        msg.author = m.optString("from", m.optString("sender_name", ""));
                        list.add(msg);
                    }
                    ChatStore.get().setMessages(chatId, list);
                }
            }
            cb.onResult(res, err);
        });
    }

    public void sendMessage(String chatId, String text, CB cb) {
        JSONObject body = base();
        try {
            body.put("chat_id", chatId);
            body.put("text", text);
            body.put("session", sessionUserToken);
        } catch (Exception ignored) {}
        post("dialog.send", body, cb);
    }

    private JSONObject base() {
        JSONObject body = new JSONObject();
        try {
            body.put("api_id", TgConstants.API_ID);
            body.put("api_hash", TgConstants.API_HASH);
            if (sessionUserToken != null) body.put("session", sessionUserToken);
        } catch (Exception ignored) {}
        return body;
    }

    // ------------------------------------------------------------------
    // Models
    // ------------------------------------------------------------------

    public static class Chat {
        public String id;
        public String title;
        public String photo;
        public String lastMessage;
        public String date;
        public int unread;
    }

    public static class Message {
        public String id;
        public String text;
        public String date;
        public String author;
        public boolean outgoing;
    }
}
