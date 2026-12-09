package com.falidgram.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.falidgram.app.databinding.ActivityChatBinding;
import com.falidgram.app.ui.ChatAdapter;
import com.falidgram.app.ui.MessageAdapter;
import com.falidgram.app.tg.TgClient;

public class ChatActivity extends AppCompatActivity {

    private ActivityChatBinding b;
    private MessageAdapter adapter;
    private LinearLayoutManager lm;
    private String chatId;

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        b = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        chatId = getIntent().getStringExtra("chat_id");
        ChatStore.Chat c = ChatStore.get(chatId);
        if (c == null) { finish(); return; }

        b.title.setText(c.name);
        final boolean real = ChatStore.isRealChat(c.id);
        if (real) {
            b.subtitle.setVisibility(android.view.View.VISIBLE);
            b.subtitle.setText(getString(R.string.conn_api));
            b.subtitle.setTextColor(
                    androidx.core.content.ContextCompat.getColor(this, R.color.tg_green));
        } else if (!c.isGroup && !c.id.equals("saved")) {
            b.subtitle.setVisibility(android.view.View.VISIBLE);
            b.subtitle.setText(c.online ? "online" : "last seen recently");
            int col = androidx.core.content.ContextCompat.getColor(this,
                    c.online ? R.color.tg_blue : R.color.text_secondary);
            b.subtitle.setTextColor(col);
        } else if (c.isGroup) {
            b.subtitle.setVisibility(android.view.View.VISIBLE);
            b.subtitle.setText("12 members");
        }
        if (c.id.equals("saved")) {
            b.subtitle.setVisibility(android.view.View.GONE);
        }

        b.avatar.setText(c.name.substring(0, 1).toUpperCase());
        b.avatar.setBackground(makeCircle(ChatAdapter.avatarColor(c.name)));

        adapter = new MessageAdapter();
        lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        b.recycler.setLayoutManager(lm);
        b.recycler.setAdapter(adapter);
        adapter.submit(c.messages);
        scrollToEnd();

        b.btnBack.setOnClickListener(v -> finish());

        b.btnSend.setOnClickListener(v -> sendCurrent());
        b.edit.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrent();
                return true;
            }
            return false;
        });

        // сбросить непрочитанные
        c.unread = 0;

        ChatStore.replyListener = () -> {
            adapter.submit(c.messages);
            scrollToEnd();
        };

        // Реальный чат: пробуем подтянуть историю (доступно для webhook-ботов)
        if (real) {
            SnackbarCompat.showShort(b.getRoot(), getString(R.string.conn_loading_history));
            ChatStore.fetchTelegramHistory(chatId, (ok, msg) -> {
                if (ok && !"empty".equals(msg) && !"0".equals(msg)) {
                    adapter.submit(c.messages);
                    scrollToEnd();
                }
            });
        }
    }

    private void sendCurrent() {
        String text = b.edit.getText().toString().trim();
        if (text.isEmpty()) return;
        b.edit.setText("");

        if (ChatStore.isRealChat(chatId)) {
            // РЕАЛЬНАЯ отправка в Telegram через Bot API
            ChatStore.sendToTelegram(chatId, text, (res, err) -> {
                if (res != null) {
                    SnackbarCompat.showShort(b.getRoot(), R.string.conn_sent);
                    refreshMessages();
                } else {
                    SnackbarCompat.showShort(b.getRoot(),
                            getString(R.string.conn_failed, err));
                }
            });
            return;
        }

        // Демо-режим: локальное сообщение + автоответ
        ChatStore.sendMessage(chatId, text);
        ChatStore.autoReply(chatId);
        refreshMessages();
    }

    private void refreshMessages() {
        ChatStore.Chat c = ChatStore.get(chatId);
        if (c == null) return;
        adapter.submit(c.messages);
        scrollToEnd();
    }

    private void scrollToEnd() {
        b.recycler.post(() -> {
            if (adapter.getItemCount() > 0) {
                lm.scrollToPositionWithOffset(adapter.getItemCount() - 1, 0);
            }
        });
    }

    private android.graphics.drawable.GradientDrawable makeCircle(int color) {
        android.graphics.drawable.GradientDrawable g =
                new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ChatStore.replyListener = null;
        InputMethodManager imm =
                (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(b.edit.getWindowToken(), 0);
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }
}
