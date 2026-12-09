package org.thunderdog.challegram.adapter;

import android.graphics.Color;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.TgClient;

import java.util.List;

/** Dialog list adapter (Telegram-style rows: avatar, title, last message, unread badge). */
public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {

    public interface OnClick { void onClick(TgClient.Chat chat); }

    private static final int[] AVATAR_COLORS = {
            0xFFFF5168, 0xFFFFC131, 0xFF65B1F9, 0xFFA4DE84, 0xFF7E73FF, 0xFF29C5D6, 0xFFFF8A5C
    };

    private final List<TgClient.Chat> items;
    private final OnClick click;

    public ChatAdapter(List<TgClient.Chat> items, OnClick click) {
        this.items = items;
        this.click = click;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        TgClient.Chat c = items.get(pos);
        h.title.setText(c.title);
        h.preview.setText(TextUtils.isEmpty(c.lastMessage) ? "—" : c.lastMessage);
        h.date.setText(c.date);
        h.avatar.setText(initials(c.title));
        h.avatar.setBackgroundColor(AVATAR_COLORS[Math.abs(c.title.hashCode()) % AVATAR_COLORS.length]);
        if (c.unread > 0) {
            h.badge.setVisibility(View.VISIBLE);
            h.badge.setText(String.valueOf(c.unread));
        } else {
            h.badge.setVisibility(View.GONE);
        }
        h.itemView.setOnClickListener(v -> click.onClick(c));
    }

    @Override
    public int getItemCount() { return items.size(); }

    private static String initials(String name) {
        String n = name.trim();
        if (n.isEmpty()) return "?";
        String[] parts = n.split("\\s+");
        if (parts.length >= 2) return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        return ("" + n.charAt(0)).toUpperCase();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView avatar, title, preview, date, badge;
        VH(View v) {
            super(v);
            avatar = v.findViewById(R.id.chat_avatar);
            title = v.findViewById(R.id.chat_title);
            preview = v.findViewById(R.id.chat_preview);
            date = v.findViewById(R.id.chat_date);
            badge = v.findViewById(R.id.chat_unread);
        }
    }
}
