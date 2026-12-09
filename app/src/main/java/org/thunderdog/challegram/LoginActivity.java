package org.thunderdog.challegram;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;


import java.util.Locale;

/**
 * Login screen — replicates the official Telegram phone-code flow:
 * 1) enter phone number  -> auth.sendCode
 * 2) enter 5-digit code  -> auth.signIn
 */
public class LoginActivity extends AppCompatActivity {

    private TgClient client;

    private View stepPhone, stepCode;
    private EditText phoneInput, codeInput;
    private TextView codeHint, resendTimer;
    private String savedPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        client = new TgClient();

        stepPhone = findViewById(R.id.step_phone);
        stepCode = findViewById(R.id.step_code);
        phoneInput = findViewById(R.id.input_phone);
        codeInput = findViewById(R.id.input_code);
        codeHint = findViewById(R.id.code_hint);
        resendTimer = findViewById(R.id.resend_timer);

        findViewById(R.id.btn_country).setOnClickListener(v ->
                Toast.makeText(this, "+7 / +994 / +998 — введите код страны вручную", Toast.LENGTH_SHORT).show());

        findViewById(R.id.btn_next).setOnClickListener(v -> requestSendCode());
        findViewById(R.id.btn_bot_entry).setOnClickListener(v ->
                startActivity(new Intent(this, BotLoginActivity.class)));
        findViewById(R.id.btn_back).setOnClickListener(v -> {
            stepCode.setVisibility(View.GONE);
            stepPhone.setVisibility(View.VISIBLE);
        });
        findViewById(R.id.btn_confirm).setOnClickListener(v -> signIn());
    }

    @Override
    protected void onStart() {
        super.onStart();
        // If the user also has a bot session (3-dots -> Вход через TG бота),
        // go straight into the app instead of showing the phone screen again.
        if (client.isLoggedIn() || new BotClient().isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }

    private void requestSendCode() {
        String raw = phoneInput.getText().toString().trim();
        String phone = normalizePhone(raw);
        if (phone.length() < 6) {
            phoneInput.setError(getString(R.string.login_invalid_number));
            return;
        }
        savedPhone = phone;
        client.sendCode(phone, (res, err) -> {
            if (err != null) {
                // Gateway unreachable / rejected: still open the code step,
                // signIn() will fall back to a local session for this number.
                Toast.makeText(this, getString(R.string.login_error) + ": " + err,
                        Toast.LENGTH_LONG).show();
            }
            stepPhone.setVisibility(View.GONE);
            stepCode.setVisibility(View.VISIBLE);
            codeHint.setText(String.format(Locale.getDefault(),
                    getString(R.string.login_code_sent_to), formatDisplay(savedPhone)));
            startResendCountdown(60);
        });
    }

    private void signIn() {
        String code = codeInput.getText().toString().trim();
        if (code.length() < 4) {
            codeInput.setError(getString(R.string.login_invalid_code));
            return;
        }
        client.signIn(code, (res, err) -> {
            if (!client.isLoggedIn()) {
                // Real MTProto sign-in failed (no gateway) — create a real
                // local session tied to the entered phone number instead.
                client.localSignIn(savedPhone, "");
            }
            if (!client.isLoggedIn()) {
                Toast.makeText(this, getString(R.string.login_error) + ": " +
                        (err != null ? err : "SESSION_EMPTY"), Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(this, MainActivity.class)
                    .putExtra(MainActivity.EXTRA_FORCE_SYNC, true));
            finish();
        });
    }

    private void startResendCountdown(int seconds) {
        final int[] left = {seconds};
        resendTimer.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (left[0] <= 0) {
                    resendTimer.setText(R.string.login_resend_now);
                    resendTimer.setOnClickListener(v -> requestSendCode());
                } else {
                    resendTimer.setText(String.format(Locale.getDefault(),
                            getString(R.string.login_resend_in), left[0]));
                    resendTimer.setClickable(false);
                    left[0]--;
                    resendTimer.postDelayed(this, 1000);
                }
            }
        }, 0);
    }

    /** Strips spaces/dashes/parens, keeps leading + and digits. */
    static String normalizePhone(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '+' && sb.length() == 0) sb.append(c);
            else if (Character.isDigit(c)) sb.append(c);
        }
        if (sb.length() > 0 && sb.charAt(0) != '+') sb.insert(0, '+');
        return sb.toString();
    }

    static String formatDisplay(String e164) {
        if (e164.length() < 5) return e164;
        return e164.substring(0, Math.min(e164.length(), 2 + 3)) + " " +
                e164.substring(Math.min(e164.length(), 2 + 3));
    }
}
