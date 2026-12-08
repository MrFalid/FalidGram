package com.falidgram.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.PopupMenu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.falidgram.app.databinding.ActivityMainBinding;
import com.falidgram.app.tg.TgClient;
import com.falidgram.app.ui.ChatAdapter;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding b;
    private ChatAdapter adapter;

    private final ActivityResultLauncher<Intent> loginLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> refresh());

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        adapter = new ChatAdapter(chat -> {
            Intent i = new Intent(this, ChatActivity.class);
            i.putExtra("chat_id", chat.id);
            startActivity(i);
        });
        b.recycler.setLayoutManager(new LinearLayoutManager(this));
        b.recycler.setAdapter(adapter);

        b.fab.setOnClickListener(v -> {
            if (App.isApiMode()) sync();
            else SnackbarCompat.showShort(v, "FalidGram v" + App.VERSION
                    + " — demo mode, sign in with Telegram API for real chats");
        });

        b.btnMenu.setOnClickListener(v -> showMenu(v));

        refresh();
    }

    private void showMenu(android.view.View anchor) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenuInflater().inflate(R.menu.main_menu, pm.getMenu());
        pm.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            if (id == R.id.menu_night) {
                App.setNight(!App.isNight());
                recreate();
                return true;
            }
            SnackbarCompat.showShort(b.getRoot(), item.getTitle() + ": coming soon in FalidGram");
            return true;
        });
        pm.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (!App.isLoggedIn()) {
            loginLauncher.launch(new Intent(this, LoginActivity.class));
            return;
        }
        if (!App.isApiMode()) ChatStore.ensureSeeded();
        adapter.submit(ChatStore.all());
        // При входе через реальный Telegram API сразу подтягиваем настоящие чаты.
        if (App.isApiMode() && ChatStore.all().isEmpty()) sync();
    }

    /** getUpdates -> список чатов из настоящего Telegram. */
    private void sync() {
        String token = TgClient.loadToken(this);
        if (token.isEmpty()) {
            SnackbarCompat.showShort(b.getRoot(), "No API token: sign in again");
            return;
        }
        SnackbarCompat.showShort(b.getRoot(), "Syncing with Telegram…");
        ChatStore.syncFromTelegram(token, (ok, msg) -> {
            if (!isFinishing()) {
                adapter.submit(ChatStore.all());
                if (!ok) SnackbarCompat.showShort(b.getRoot(), "API error: " + msg);
                else if ("empty".equals(msg))
                    SnackbarCompat.showShort(b.getRoot(), R.string.conn_updates_empty);
                else SnackbarCompat.showShort(b.getRoot(), "Loaded chats from Telegram ✓");
            }
        });
    }
}
