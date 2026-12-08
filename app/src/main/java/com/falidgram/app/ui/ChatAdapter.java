package com.falidgram.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.falidgram.app.ChatStore;
import com.falidgram.app.R;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.VH> {

    public interface OnChatClick { void onClick(ChatStore.Chat chat); }

    private final List<ChatStore.Chat> items = new ArrayList<>();
    private final OnChatClick click;

    public ChatAdapter(OnChatClick click) {
        this.click = click;
    }

    public void submit(List<ChatStore.Chat> chats) {
        items.clear();
        items.addAll(chats);
        notifyDataSetChanged();
    }

    static int dp(View v, float d) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, d,
                v.getResources().getDisplayMetrics());
    }

    static int attrColor(View v, int attr) {
        TypedValue tv = new TypedValue();
        v.getContext().getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    /** Цвет аватара как в Telegram: детерминирован по имени. */
    public static int avatarColor(String name) {
        String[] palette = {"#FF8A65", "#4FC3F7", "#BA68C8", "#81C784",
                "#FFD54F", "#F06292", "#4DB6AC", "#7986CB"};
        int idx = Math.abs(name.hashCode()) % palette.length;
        return Color.parseColor(palette[idx]);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        ChatStore.Chat c = items.get(position);

        h.name.setText(c.name);
        h.preview.setText(c.lastMessage);
        h.time.setText(c.lastTime);

        h.avatar.setText(firstLetter(c.name));
        GradientDrawable av = new GradientDrawable();
        av.setShape(GradientDrawable.OVAL);
        av.setColor(avatarColor(c.name));
        h.avatar.setBackground(av);

        h.unread.setVisibility(c.unread > 0 ? View.VISIBLE : View.GONE);
        h.unread.setText(String.valueOf(c.unread));

        h.pin.setVisibility(c.pinned && c.unread == 0 ? View.VISIBLE : View.GONE);

        h.status.setVisibility(!c.isGroup && !c.id.equals("saved") ? View.VISIBLE : View.GONE);
        if (c.online) {
            h.status.setText("online");
            h.status.setTextColor(attrColor(h.itemView, R.attr.accent));
        } else {
            h.status.setText("last seen recently");
            h.status.setTextColor(attrColor(h.itemView, R.attr.textSecondary));
        }

        h.itemView.setOnClickListener(v -> click.onClick(c));
    }

    private static String firstLetter(String s) {
        s = s.trim();
        return s.isEmpty() ? "?" : s.substring(0, 1).toUpperCase();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView avatar, name, preview, time, status, unread, pin;

        VH(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.avatar);
            name = itemView.findViewById(R.id.name);
            preview = itemView.findViewById(R.id.preview);
            time = itemView.findViewById(R.id.time);
            status = itemView.findViewById(R.id.status);
            unread = itemView.findViewById(R.id.unread);
            pin = itemView.findViewById(R.id.pin);

            // бейдж непрочитанных — скруглённый
            GradientDrawable badge = new GradientDrawable();
            badge.setColor(attrColor(itemView, R.attr.accent));
            badge.setCornerRadius(dp(itemView, 11));
            unread.setBackground(badge);
        }
    }
}
