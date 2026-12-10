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
 * Bot-side client: talks to the Telegram Bot API (api.telegram.org/bot<token>).
 *
 * A bot cannot see user-to-user private dialogs, so FalidGram uses a shared
 * "relay" chat: every bot account sends its messages there, and reads back
 * updates from it. That way two users who logged in via different bot tokens
 * can actually chat with each other 1-in-1 through the bot relay.
 */
public class BotClient {

    public interface CB {
        void onResult(JSONObject result, String error);
    }

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    /** Shared relay chat used by all FalidGram bot sessions. */
    public static final String RELAY_CHAT_ID = "-1002549673457";

    private final OkHttpClient http = new OkHttpClient();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SecurePrefs prefs;

    private String token;      // bot token entered by the user
    private JSONObject me;     // bot identity returned by getMe
    private long lastUpdateId = 0;

    public BotClient() {
        prefs = new SecurePrefs(App.inst(), "bot_session");
        token = prefs.getString("token", null);
        String meRaw = prefs.getString("me", null);
        if (meRaw != null) {
            try { me = new JSONObject(meRaw); } catch (Exception ignored) {}
        }
        lastUpdateId = prefs.getLong("last_update", 0);
    }

    public boolean isLoggedIn() {
        return token != null && me != null;
    }

    public String token() {
        return token;
    }

    public JSONObject me() {
        return me;
    }

    public void logout() {
        token = null;
        me = null;
        lastUpdateId = 0;
        prefs.clear();
    }

    // ------------------------------------------------------------------
    // Low level call
    // ------------------------------------------------------------------

    private void call(String method, JSONObject body, CB cb) {
        if (token == null) { cb.onResult(null, "NO_TOKEN"); return; }
        String url = "https://api.telegram.org/bot" + token + "/" + method;
        Request req = new Request.Builder()
                .url(url)
                .post(RequestBody.create(body.toString(), JSON))
                .build();
        http.newCall(req).enqueue(new Callback() {
            @Override
            public void onFailure(Call c, IOException e) {
                main.post(() -> cb.onResult(null, "NETWORK_ERROR: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call c, Response response) {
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
                    if (!json.optBoolean("ok", false)) {
                        err = json.optString("description", "UNKNOWN_ERROR");
                    }
                } catch (Exception e) {
                    err = "PARSE_ERROR";
                }
                final JSONObject fj = json;
                final String fe = err;
                main.post(() -> cb.onResult(fj, fe));
            }
        });
    }

    // ------------------------------------------------------------------
    // Auth
    // ------------------------------------------------------------------

    /** Validate the token the user typed (bots.getMe). */
    public void login(String botToken, CB cb) {
        String t = botToken == null ? "" : botToken.trim();
        if (t.isEmpty() || !t.contains(":")) {
            cb.onResult(null, "INVALID_TOKEN");
            return;
        }
        this.token = t;
        call("getMe", new JSONObject(), (res, err) -> {
            if (err == null && res != null) {
                JSONObject bot = res.optJSONObject("result");
                if (bot != null) {
                    me = bot;
                    prefs.putString("token", token);
                    prefs.putString("me", me.toString());
                } else {
                    err = "BAD_RESPONSE";
                }
            }
            if (err != null) token = null;
            cb.onResult(res, err);
        });
    }

    /** Make sure the bot has joined the relay chat (silently ignore errors). */
    public void ensureRelay(CB cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("chat_id", RELAY_CHAT_ID);
            body.put("text", "FalidGram: сессия активна");
            body.put("disable_notification", true);
        } catch (Exception ignored) {}
        call("sendMessage", body, cb);
    }

    // ------------------------------------------------------------------
    // Messages
    // ------------------------------------------------------------------

    /** Send a message into the relay chat under our display name. */
    public void sendMessage(String chatId, String text, String displayName, CB cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("chat_id", chatId);
            body.put("text", "[[" + displayName + "]] " + text);
            body.put("disable_notification", true);
        } catch (Exception ignored) {}
        call("sendMessage", body, cb);
    }

    /** Pull new updates from the relay chat and push them into ChatStore. */
    public void pollUpdates() {
        if (token == null) return;
        JSONObject body = new JSONObject();
        try {
            body.put("offset", lastUpdateId + 1);
            body.put("timeout", 0);
            body.put("limit", 100);
        } catch (Exception ignored) {}
        call("getUpdates", body, (res, err) -> {
            if (err != null || res == null) return;
            JSONArray arr = res.optJSONArray("result");
            if (arr == null) return;
            long myId = me != null ? me.optLong("id", 0) : 0;
            String myName = botDisplayName();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject up = arr.optJSONObject(i);
                if (up == null) continue;
                lastUpdateId = Math.max(lastUpdateId, up.optLong("update_id", 0));
                JSONObject msg = up.optJSONObject("message");
                if (msg == null) msg = up.optJSONObject("channel_post");
                if (msg == null) continue;
                long from = msg.optLong("from", 0);
                JSONObject sender = msg.optJSONObject("from");
                long senderId = sender != null ? sender.optLong("id", 0) : -1;
                // skip our own posts
                if (senderId == myId) continue;
                int chatIdInt = 0;
                JSONObject chat = msg.optJSONObject("chat");
                if (chat != null) chatIdInt = chat.optInt("id", 0);
                String chatId = String.valueOf(chatIdInt);
                String raw = msg.optString("text", "");
                String author = "";
                String text = raw;
                // Our tagging format: [[Name]] message
                if (raw.startsWith("[[") ) {
                    int end = raw.indexOf("]]");
                    if (end > 2) {
                        author = raw.substring(2, end);
                        text = raw.substring(Math.min(end + 2, raw.length())).trim();
                    }
                }
                if (author.isEmpty() && sender != null) {
                    author = sender.optString("username", sender.optString("first_name", ""));
                }
                TgClient.Message m = new TgClient.Message();
                m.id = msg.optString("message_id", String.valueOf(System.currentTimeMillis()));
                m.text = text;
                m.author = author;
                m.date = "";
                m.outgoing = false;
                ChatStore.get().appendIncoming(chatId, m);
            }
            prefs.putLong("last_update", lastUpdateId);
        });
    }

    /** Display name shown to the other side ("bot username" or token tail). */
    public String botDisplayName() {
        if (me != null) {
            String u = me.optString("username", "");
            if (!u.isEmpty()) return u;
            String f = me.optString("first_name", "");
            if (!f.isEmpty()) return f;
        }
        return "user-" + (token != null && token.length() > 4
                ? token.substring(0, 4) : "anon");
    }

    /** Ensure the relay chat exists in the local chat list. */
    public void syncRelayChat() {
        List<TgClient.Chat> chats = ChatStore.get().chats();
        for (TgClient.Chat c : chats) {
            if (c.id.equals(RELAY_CHAT_ID)) return;
        }
        List<TgClient.Chat> list = new ArrayList<>(chats);
        TgClient.Chat relay = new TgClient.Chat();
        relay.id = RELAY_CHAT_ID;
        relay.title = "FalidGram Chat";
        relay.lastMessage = "";
        relay.unread = 0;
        relay.date = "";
        list.add(0, relay);
        ChatStore.get().replaceAll(list);
    }
}
