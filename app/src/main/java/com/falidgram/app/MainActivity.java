package com.falidgram.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.PopupMenu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.falidgram.app.databinding.ActivityMainBinding;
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

        b.fab.setOnClickListener(v ->
                SnackbarCompat.showShort(v, "FalidGram v" + App.VERSION + " — demo fork"));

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
        adapter.submit(ChatStore.all());
    }
}
