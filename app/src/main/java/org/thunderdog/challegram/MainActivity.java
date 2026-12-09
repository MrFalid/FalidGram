package org.thunderdog.challegram;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.thunderdog.challegram.adapter.ChatAdapter;

/** Chat list ("Чаты") — the main Telegram screen. */
public class MainActivity extends AppCompatActivity implements ChatStore.Listener {

    public static final String EXTRA_FORCE_SYNC = "force_sync";

    private TgClient client;
    private ChatAdapter adapter;
    private SwipeRefreshLayout refresh;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        client = new TgClient();
        if (!client.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        emptyView = findViewById(R.id.empty_chats);
        refresh = findViewById(R.id.swipe_refresh);
        RecyclerView list = findViewById(R.id.chat_list);
        adapter = new ChatAdapter(ChatStore.get().chats(), chat -> {
            startActivity(new Intent(MainActivity.this, ChatActivity.class)
                    .putExtra(ChatActivity.EXTRA_CHAT_ID, chat.id)
                    .putExtra(ChatActivity.EXTRA_CHAT_TITLE, chat.title));
        });
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.btn_menu).setOnClickListener(v -> showMainMenu());
        findViewById(R.id.btn_search).setOnClickListener(v ->
                SnackbarCompat.show(list, getString(R.string.search_placeholder)));
        findViewById(R.id.fab_edit).setOnClickListener(v ->
                SnackbarCompat.show(list, getString(R.string.new_chat_placeholder)));

        refresh.setOnRefreshListener(this::syncDialogs);
        ChatStore.get().addListener(this);

        boolean force = getIntent().getBooleanExtra(EXTRA_FORCE_SYNC, false);
        syncDialogs();
        if (force) syncDialogs();
    }

    private void syncDialogs() {
        refresh.setRefreshing(true);
        client.getDialogs((res, err) -> {
            refresh.setRefreshing(false);
            adapter.notifyDataSetChanged();
            updateEmpty();
            if (err != null && ChatStore.get().chats().isEmpty()) {
                SnackbarCompat.show(findViewById(android.R.id.content),
                        getString(R.string.sync_error) + ": " + err);
            }
        });
    }

    @Override
    public void onChanged() {
        runOnUiThread(() -> {
            adapter.notifyDataSetChanged();
            updateEmpty();
        });
    }

    private void updateEmpty() {
        emptyView.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
    }

    /** Popup shown by the 3-dots button: standard items + "Вход через TG бота". */
    private void showMainMenu() {
        String[] items = {
                getString(R.string.menu_settings),
                getString(R.string.menu_night),
                getString(R.string.menu_data),
                getString(R.string.menu_bot_login),
        };
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.app_name)
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0:
                            startActivity(new Intent(this, SettingsActivity.class));
                            break;
                        case 1:
                        case 2:
                            SnackbarCompat.show(findViewById(android.R.id.content),
                                    getString(R.string.settings_soon));
                            break;
                        case 3:
                            startActivity(new Intent(this, BotLoginActivity.class));
                            break;
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        ChatStore.get().removeListener(this);
        super.onDestroy();
    }
}
