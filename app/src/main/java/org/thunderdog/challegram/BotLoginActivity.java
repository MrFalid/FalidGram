package org.thunderdog.challegram;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * "Вход через TG бота" — opened from the 3-dots menu.
 * Asks for a Telegram Bot API token (@BotFather -> /newbot) and validates it
 * with bots.getMe before creating the session.
 */
public class BotLoginActivity extends AppCompatActivity {

    private BotClient bot;
    private EditText tokenInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bot_login);

        bot = new BotClient();
        tokenInput = findViewById(R.id.input_token);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_help).setOnClickListener(v -> Toast.makeText(this,
                "Создайте бота у @BotFather в Telegram (/newbot) и вставьте сюда выданный токен",
                Toast.LENGTH_LONG).show());
        findViewById(R.id.btn_bot_login).setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        String token = tokenInput.getText().toString().trim();
        if (TextUtils.isEmpty(token) || !token.contains(":")) {
            tokenInput.setError(getString(R.string.bot_invalid_token));
            return;
        }
        findViewById(R.id.bot_progress).setVisibility(android.view.View.VISIBLE);
        bot.login(token, (res, err) -> {
            findViewById(R.id.bot_progress).setVisibility(android.view.View.GONE);
            if (err != null || !bot.isLoggedIn()) {
                Toast.makeText(this, getString(R.string.bot_login_error) + ": " +
                        (err != null ? err : "UNKNOWN"), Toast.LENGTH_LONG).show();
                return;
            }
            // Join / verify the shared relay chat, then go to the list.
            bot.ensureRelay((r2, e2) -> {
                bot.syncRelayChat();
                startActivity(new Intent(BotLoginActivity.this, MainActivity.class)
                        .putExtra(MainActivity.EXTRA_FORCE_SYNC, true));
                finish();
            });
        });
    }
}
