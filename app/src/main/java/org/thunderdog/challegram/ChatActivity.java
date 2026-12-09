package org.thunderdog.challegram;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.adapter.MessageAdapter;

/** One-on-one chat screen with Telegram-style bubbles and input bar. */
public class ChatActivity extends AppCompatActivity implements ChatStore.Listener {

    public static final String EXTRA_CHAT_ID = "chat_id";
    public static final String EXTRA_CHAT_TITLE = "chat_title";

    private String chatId;
    private TgClient client;
    private MessageAdapter adapter;
    private EditText input;
    private RecyclerView list;
    private LinearLayoutManager lm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        client = new TgClient();
        chatId = getIntent().getStringExtra(EXTRA_CHAT_ID);
        String title = getIntent().getStringExtra(EXTRA_CHAT_TITLE);

        ((TextView) findViewById(R.id.chat_title)).setText(title);
        ((ImageButton) findViewById(R.id.btn_back)).setOnClickListener(v -> finish());
        findViewById(R.id.btn_attach).setOnClickListener(v ->
                SnackbarCompat.show(list, getString(R.string.attach_placeholder)));

        list = findViewById(R.id.msg_list);
        lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        list.setLayoutManager(lm);
        adapter = new MessageAdapter(ChatStore.get().messages(chatId));
        list.setAdapter(adapter);

        input = findViewById(R.id.input_message);
        ImageButton send = findViewById(R.id.btn_send);
        send.setOnClickListener(v -> sendCurrentText());
        input.setOnEditorActionListener((tv, actionId, ev) -> {
            if (ev == null || ev.getAction() == android.view.inputmethod.EditorInfo.IME_ACTION_SEND
                    || ev.getAction() == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                sendCurrentText();
                return true;
            }
            return false;
        });

        ChatStore.get().addListener(this);
        loadMessages();
    }

    private void loadMessages() {
        client.getMessages(chatId, (res, err) -> {
            adapter.notifyDataSetChanged();
            scrollToBottom();
        });
    }

    private void sendCurrentText() {
        String text = input.getText().toString().trim();
        if (TextUtils.isEmpty(text)) return;
        input.setText("");
        TgClient.Message m = new TgClient.Message();
        m.id = String.valueOf(System.currentTimeMillis());
        m.text = text;
        m.outgoing = true;
        m.date = "";
        ChatStore.get().appendMessage(chatId, m);
        scrollToBottom();
        client.sendMessage(chatId, text, (res, err) -> {
            if (err != null) {
                SnackbarCompat.show(list, getString(R.string.send_failed) + ": " + err);
            }
        });
    }

    private void scrollToBottom() {
        if (adapter.getItemCount() > 0) {
            list.scrollToPosition(adapter.getItemCount() - 1);
        }
    }

    @Override
    public void onChanged() {
        runOnUiThread(() -> {
            adapter.notifyDataSetChanged();
            scrollToBottom();
        });
    }

    @Override
    protected void onDestroy() {
        ChatStore.get().removeListener(this);
        super.onDestroy();
    }
}
