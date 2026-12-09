package com.falidgram.app;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.falidgram.app.databinding.ActivitySettingsBinding;
import com.falidgram.app.tg.SecurePrefs;
import com.falidgram.app.tg.TgClient;
import com.falidgram.app.tg.TgConstants;
import com.falidgram.app.ui.ChatAdapter;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        ActivitySettingsBinding b = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnBack.setOnClickListener(v -> finish());

        String token = TgClient.loadToken(this);
        String name = App.userName();
        b.avatar.setText(name.substring(0, 1).toUpperCase());
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(ChatAdapter.avatarColor(name));
        b.avatar.setBackground(g);

        b.name.setText(name);
        b.phone.setText(App.userPhone());
        b.username.setText("@falid");
        b.version.setText(getString(R.string.settings_version, App.VERSION));

        b.apiInfo.setText("api_id    : " + TgConstants.API_ID
                + "\napi_hash  : " + TgConstants.API_HASH
                + "\ntoken     : " + (token.isEmpty() ? "not connected" : SecurePrefs.mask(token))
                + "\nmode      : " + (App.isApiMode() ? "Telegram API (online)" : "demo (offline)")
                + "\nendpoint  : https://api.telegram.org");

        bindRow(b.rowNotifications.getRoot(), R.string.settings_notifications);
        bindRow(b.rowAppearance.getRoot(), R.string.settings_appearance);
        bindRow(b.rowData.getRoot(), R.string.settings_data);
        bindRow(b.rowPrivacy.getRoot(), R.string.settings_privacy);
        bindRow(b.rowDevices.getRoot(), R.string.settings_devices);
        bindRow(b.rowLanguage.getRoot(), R.string.settings_language);
        bindRow(b.rowFaq.getRoot(), R.string.settings_faq);

        // --- реальное подключение: синхронизация и отключение ---
        View rowRefresh = b.rowRefresh.getRoot();
        ((TextView) rowRefresh.findViewById(R.id.rowTitle)).setText(R.string.conn_refresh);
        rowRefresh.setOnClickListener(v -> {
            if (token.isEmpty()) {
                SnackbarCompat.showShort(v, "Not connected to Telegram API");
                return;
            }
            SnackbarCompat.showShort(v, getString(R.string.login_token_checking));
            ChatStore.syncFromTelegram(token, (ok, msg) -> SnackbarCompat.showShort(
                    v, ok ? ("Synced ✓ " + ("empty".equals(msg) ? "(no updates yet)" : msg + " chat(s)"))
                          : getString(R.string.conn_failed, msg)));
        });

        View rowDisconnect = b.rowDisconnect.getRoot();
        ((TextView) rowDisconnect.findViewById(R.id.rowTitle)).setText(R.string.conn_disconnect);
        rowDisconnect.setOnClickListener(v -> {
            if (token.isEmpty()) {
                SnackbarCompat.showShort(v, "Already offline (demo mode)");
                return;
            }
            new AlertDialog.Builder(this)
                    .setMessage(R.string.logout_confirm)
                    .setPositiveButton(R.string.ok, (d, w) -> {
                        TgClient.clearToken(this);
                        App.logout();
                        Intent i = new Intent(this, MainActivity.class);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        b.logout.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setMessage(R.string.logout_confirm)
                        .setPositiveButton(R.string.ok, (d, w) -> {
                            App.logout();
                            Intent i = new Intent(this, MainActivity.class);
                            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(i);
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());
    }

    private void bindRow(View row, int titleRes) {
        ((TextView) row.findViewById(R.id.rowTitle)).setText(titleRes);
        row.setOnClickListener(v ->
                SnackbarCompat.showShort(v, getString(titleRes) + ": coming soon in FalidGram"));
    }
}
