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
import com.falidgram.app.ui.ChatAdapter;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        ActivitySettingsBinding b = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnBack.setOnClickListener(v -> finish());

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

        bindRow(b.rowNotifications, R.string.settings_notifications);
        bindRow(b.rowAppearance, R.string.settings_appearance);
        bindRow(b.rowData, R.string.settings_data);
        bindRow(b.rowPrivacy, R.string.settings_privacy);
        bindRow(b.rowDevices, R.string.settings_devices);
        bindRow(b.rowLanguage, R.string.settings_language);
        bindRow(b.rowFaq, R.string.settings_faq);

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
