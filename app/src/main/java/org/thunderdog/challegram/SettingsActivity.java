package org.thunderdog.challegram;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

/** Settings / profile screen — same row list style as Telegram-Android. */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        TgClient client = new TgClient();
        JSONObject me = client.me();
        String name = me != null ?
                (me.optString("first_name", "") + " " + me.optString("last_name", "")).trim() :
                getString(R.string.app_name);
        String phone = me != null ? LoginActivity.formatDisplay(
                LoginActivity.normalizePhone(me.optString("phone_number", ""))) : "";

        ((TextView) findViewById(R.id.profile_name)).setText(name.isEmpty() ? getString(R.string.app_name) : name);
        ((TextView) findViewById(R.id.profile_phone)).setText(phone.isEmpty() ? getString(R.string.settings_no_phone) : phone);
        ((TextView) findViewById(R.id.row_api_id)).setText(String.valueOf(TgConstants.API_ID));

        findViewById(R.id.row_night).setOnClickListener(v ->
                SnackbarCompat.show(findViewById(android.R.id.content), getString(R.string.settings_soon)));
        findViewById(R.id.row_language).setOnClickListener(v ->
                SnackbarCompat.show(findViewById(android.R.id.content), getString(R.string.settings_soon)));
        findViewById(R.id.row_data).setOnClickListener(v ->
                SnackbarCompat.show(findViewById(android.R.id.content), getString(R.string.settings_soon)));

        findViewById(R.id.row_logout).setOnClickListener(v -> {
            client.logout();
            ChatStore.get().clear();
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        });
    }
}
