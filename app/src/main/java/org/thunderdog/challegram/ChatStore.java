package org.thunderdog.challegram;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In-memory store for dialogs and messages (mirrors the ChatsStorage idea). */
public class ChatStore {

    public interface Listener {
        void onChanged();
    }

    private static ChatStore inst;

    private final List<TgClient.Chat> chats = new ArrayList<>();
    private final Map<String, List<TgClient.Message>> messages = new HashMap<>();
    private final List<Listener> listeners = new ArrayList<>();

    public static ChatStore get() {
        if (inst == null) inst = new ChatStore();
        return inst;
    }

    public void addListener(Listener l) { listeners.add(l); }
    public void removeListener(Listener l) { listeners.remove(l); }

    private void notifyChanged() {
        for (Listener l : new ArrayList<>(listeners)) l.onChanged();
    }

    public List<TgClient.Chat> chats() { return chats; }

    public TgClient.Chat chatById(String id) {
        for (TgClient.Chat c : chats) if (c.id.equals(id)) return c;
        return null;
    }

    public List<TgClient.Message> messages(String chatId) {
        return messages.getOrDefault(chatId, new ArrayList<>());
    }

    public void replaceAll(List<TgClient.Chat> newChats) {
        chats.clear();
        chats.addAll(newChats);
        notifyChanged();
    }

    public void setMessages(String chatId, List<TgClient.Message> list) {
        messages.put(chatId, list);
        notifyChanged();
    }

    public void appendMessage(String chatId, TgClient.Message m) {
        messages.computeIfAbsent(chatId, k -> new ArrayList<>()).add(m);
        for (TgClient.Chat c : chats) {
            if (c.id.equals(chatId)) { c.lastMessage = m.text; break; }
        }
        notifyChanged();
    }

    /** Append an incoming (relay-polled) message, skipping duplicates. */
    public void appendIncoming(String chatId, TgClient.Message m) {
        List<TgClient.Message> list = messages.computeIfAbsent(chatId, k -> new ArrayList<>());
        for (TgClient.Message x : list) {
            if (x.id.equals(m.id) && !x.outgoing) return; // already polled
        }
        list.add(m);
        for (TgClient.Chat c : chats) {
            if (c.id.equals(chatId)) { c.lastMessage = m.text; c.unread++; break; }
        }
        notifyChanged();
    }

    public void clear() {
        chats.clear();
        messages.clear();
        notifyChanged();
    }
}
