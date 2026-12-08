package com.falidgram.app.ui;

import android.graphics.Color;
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

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_IN = 0, TYPE_OUT = 1;

    private final List<ChatStore.Message> items = new ArrayList<>();

    public void submit(List<ChatStore.Message> msgs) {
        items.clear();
        items.addAll(msgs);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).out ? TYPE_OUT : TYPE_IN;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_OUT ? R.layout.item_msg_out : R.layout.item_msg_in;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        VH h = (VH) holder;
        ChatStore.Message m = items.get(position);
        h.text.setText(m.text);
        h.time.setText(m.time);
        if (m.author != null) {
            h.author.setVisibility(View.VISIBLE);
            h.author.setText(m.author);
            h.author.setTextColor(ChatAdapter.avatarColor(m.author));
        } else {
            h.author.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static int attrColor(View v, int attr) {
        TypedValue tv = new TypedValue();
        v.getContext().getTheme().resolveAttribute(attr, tv, true);
        return tv.data;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView text, time, author;

        VH(@NonNull View itemView) {
            super(itemView);
            text = itemView.findViewById(R.id.msgText);
            time = itemView.findViewById(R.id.msgTime);
            author = itemView.findViewById(R.id.msgAuthor);
            int bubble = attrColor(itemView, itemView.getId() == R.id.rootOut
                    ? R.attr.bubbleOut : R.attr.bubbleIn);
            // фон берём из разметки; подгоняем только текст времени
            time.setTextColor(bubble == Color.TRANSPARENT ? Color.GRAY : dim(bubble));
        }

        static int dim(int c) {
            float f = 0.55f;
            int a = Color.alpha(c);
            int r = (int) (Color.red(c) * f), g = (int) (Color.green(c) * f), b = (int) (Color.blue(c) * f);
            return Color.argb(a, r, g, b);
        }
    }
}
