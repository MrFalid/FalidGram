package com.falidgram.app;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Хранилище чатов и сообщений (демо-данные, локально). */
public class ChatStore {

    public static class Chat {
        public final String id;
        public final String name;
        public String lastMessage;
        public String lastTime;
        public int unread;
        public boolean online;
        public boolean isGroup;
        public boolean pinned;
        public final List<Message> messages = new ArrayList<>();

        Chat(String id, String name, String lastMessage, String lastTime,
             int unread, boolean online, boolean isGroup, boolean pinned) {
            this.id = id;
            this.name = name;
            this.lastMessage = lastMessage;
            this.lastTime = lastTime;
            this.unread = unread;
            this.online = online;
            this.isGroup = isGroup;
            this.pinned = pinned;
        }
    }

    public static class Message {
        public final boolean out;
        public final String text;
        public final String time;
        public final String author; // для групп

        Message(boolean out, String text, String time, String author) {
            this.out = out;
            this.text = text;
            this.time = time;
            this.author = author;
        }
    }

    private static final Map<String, Chat> CHATS = new HashMap<>();
    private static final List<String> ORDER = new ArrayList<>();

    private static Chat add(Chat c) {
        CHATS.put(c.id, c);
        ORDER.add(c.id);
        return c;
    }

    static {
        seed();
    }

    private static void seed() {
        Chat saved = add(new Chat("saved", "Saved Messages",
                "Welcome to FalidGram!", "21:37", 0, false, false, true));
        saved.messages.add(new Message(true, "Welcome to FalidGram!", "21:37", null));
        saved.messages.add(new Message(true, "This is your self-chat. Here you can save messages, links and files.", "21:37", null));

        Chat falil = add(new Chat("falil", "Falil Developer",
                "FalidGram build is ready 🚀", "20:14", 2, true, false, true));
        falil.messages.add(new Message(false, "Hi! How is the fork going?", "20:02", null));
        falil.messages.add(new Message(true, "Almost done, renaming everything to FalidGram 😄", "20:05", null));
        falil.messages.add(new Message(false, "Nice. Don\'t forget about the icon", "20:10", null));
        falil.messages.add(new Message(false, "FalidGram build is ready 🚀", "20:14", null));

        Chat artur = add(new Chat("artur", "Artur",
                "Voice message (1:12)", "19:48", 0, true, false, false));
        artur.messages.add(new Message(false, "Hey, did you see the new Telegram update?", "19:30", null));
        artur.messages.add(new Message(true, "Yeah, we should port some features to FalidGram", "19:40", null));
        artur.messages.add(new Message(false, "Voice message (1:12)", "19:48", null));

        Chat team = add(new Chat("team", "FalidGram Team",
                "Ilya: v0.0.1 pushing to GitHub", "18:22", 5, false, true, false));
        team.messages.add(new Message(false, "Dmitry", "Repo created ✅", "17:50", "Dmitry"));
        team.messages.add(new Message(false, "Ilya", "v0.0.1 pushing to GitHub", "18:22", "Ilya"));

        Chat design = add(new Chat("design", "Design Channel",
                "New FalidGram logo — vote now!", "Mon", 1, false, true, false));
        design.messages.add(new Message(false, "Admin", "New FalidGram logo — vote now! 🔥", "Mon", "Admin"));

        Chat mom = add(new Chat("mom", "Mom ❤️",
                "Call me when you are free", "Sun", 0, false, false, false));
        mom.messages.add(new Message(false, "How are you, sweetie?", "Sun 12:10", null));
        mom.messages.add(new Message(true, "All good, busy with the app!", "Sun 12:15", null));
        mom.messages.add(new Message(false, "Call me when you are free", "Sun 12:16", null));

        Chat support = add(new Chat("support", "Telegram Tips",
                "Did you know? Pin your favorite chats…", "Sat", 0, false, true, false));
        support.messages.add(new Message(false, "Tips bot",
                "Did you know? You can pin your favorite chats in FalidGram too 😉", "Sat", "Tips bot"));
    }

    public static List<Chat> all() {
        List<Chat> list = new ArrayList<>();
        for (String id : ORDER) list.add(CHATS.get(id));
        // закреплённые сверху
        List<Chat> pinned = new ArrayList<>(), rest = new ArrayList<>();
        for (Chat c : list) (c.pinned ? pinned : rest).add(c);
        pinned.addAll(rest);
        return pinned;
    }

    public static Chat get(String id) {
        return CHATS.get(id);
    }

    public static void sendMessage(String chatId, String text) {
        Chat c = CHATS.get(chatId);
        if (c == null) return;
        String time = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
                .format(new java.util.Date());
        c.messages.add(new Message(true, text, time, null));
        c.lastMessage = text;
        c.lastTime = time;
    }

    /** Простой автоответ, чтобы чат выглядел "живым". */
    public static void autoReply(String chatId) {
        final Chat c = CHATS.get(chatId);
        if (c == null || c.id.equals("saved")) return;
        String[] replies = {
                "👍",
                "Interesting! Tell me more",
                "Ok, got it",
                "Haha, nice one 😄",
                "Let\'s discuss it later",
                "Sure, FalidGram works great 🚀"
        };
        final String reply = replies[(int) (Math.random() * replies.length)];
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        main.postDelayed(() -> {
            String time = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
                    .format(new java.util.Date());
            c.messages.add(new Message(false, reply, time, c.isGroup ? "Member" : null));
            c.lastMessage = reply;
            c.lastTime = time;
            if (replyListener != null) replyListener.run();
        }, 1200 + (long) (Math.random() * 1500));
    }

    public static Runnable replyListener;

    public static void reset() {
        CHATS.clear();
        ORDER.clear();
        seed();
    }
}
