package org.thunderdog.challegram.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.TgClient;

import java.util.List;

/** Message bubbles — outgoing on the right (blue), incoming on the left (white). */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int IN = 0, OUT = 1;

    private final List<TgClient.Message> items;

    public MessageAdapter(List<TgClient.Message> items) {
        this.items = items;
    }

    @Override
    public int getItemViewType(int pos) {
        return items.get(pos).outgoing ? OUT : IN;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        int layout = type == OUT ? R.layout.item_msg_out : R.layout.item_msg_in;
        return new VH(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
        TgClient.Message m = items.get(pos);
        VH h = (VH) holder;
        h.text.setText(m.text);
        h.date.setText(m.date);
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        final TextView text, date;
        VH(View v) {
            super(v);
            text = v.findViewById(R.id.msg_text);
            date = v.findViewById(R.id.msg_date);
        }
    }
}
