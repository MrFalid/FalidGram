package com.falidgram.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.falidgram.app.databinding.ActivityLoginBinding;
import com.falidgram.app.tg.SecurePrefs;
import com.falidgram.app.tg.TgClient;
import com.falidgram.app.tg.TgConstants;

/**
 * Экран входа с двумя путями:
 *  1) Telegram API — реальное подключение к api.telegram.org (токен бота);
 *  2) Demo mode — локальный предпросмотр интерфейса без сети.
 */
public class LoginActivity extends AppCompatActivity {

    private static final int STEP_MODE = 0;
    private static final int STEP_PHONE = 1;
    private static final int STEP_CODE = 2;
    private static final int STEP_TOKEN = 3;

    private ActivityLoginBinding b;
    private int step = STEP_MODE;
    private String phone = "";
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.apiCreds.setText("api_id   : " + TgConstants.API_ID
                + "\napi_hash : " + TgConstants.API_HASH
                + "\ndevice   : " + TgConstants.DEVICE_MODEL
                + "\nendpoint : https://api.telegram.org");

        b.btnModeApi.setOnClickListener(v -> setStep(STEP_TOKEN));
        b.btnModeDemo.setOnClickListener(v -> setStep(STEP_PHONE));
        b.btnBackStep.setOnClickListener(v -> back());
        b.btnNext.setOnClickListener(v -> onNext());

        clearErrorOnType(b.editPhone, b.phoneError);
        clearErrorOnType(b.editCode, b.codeError);
        clearErrorOnType(b.editToken, b.tokenError);

        setStep(STEP_MODE);
    }

    private void back() {
        setStep(STEP_MODE);
    }

    private void setStep(int s) {
        step = s;
        b.modePanel.setVisibility(s == STEP_MODE ? View.VISIBLE : View.GONE);
        b.phonePanel.setVisibility(s == STEP_PHONE ? View.VISIBLE : View.GONE);
        b.codePanel.setVisibility(s == STEP_CODE ? View.VISIBLE : View.GONE);
        b.tokenPanel.setVisibility(s == STEP_TOKEN ? View.VISIBLE : View.GONE);
        b.btnBackStep.setVisibility(s == STEP_MODE ? View.GONE : View.VISIBLE);

        switch (s) {
            case STEP_CODE:  b.btnNext.setText("SIGN IN"); break;
            case STEP_TOKEN: b.btnNext.setText(R.string.login_next_btn); break;
            default:         b.btnNext.setText(R.string.login_next); break;
        }
        setStatus(null);
    }

    private void onNext() {
        if (busy) return;
        switch (step) {
            case STEP_PHONE: goToCodeStep(); break;
            case STEP_CODE:  doDemoLogin(); break;
            case STEP_TOKEN: doApiLogin(); break;
            default:         setStep(STEP_PHONE); break;
        }
    }

    // ---- демо-вход (номер + код) ----

    private void goToCodeStep() {
        phone = b.editPhone.getText().toString().trim();
        if (phone.replaceAll("[^0-9]", "").length() < 7) {
            b.phoneError.setVisibility(View.VISIBLE);
            return;
        }
        b.codeSubtitle.setText(getString(R.string.login_code_subtitle, phone));
        setStep(STEP_CODE);
    }

    private void doDemoLogin() {
        if (b.editCode.getText().toString().trim().length() != 5) {
            b.codeError.setVisibility(View.VISIBLE);
            return;
        }
        App.login(phone, "Falid", App.MODE_DEMO);
        setResult(RESULT_OK);
        finish();
    }

    // ---- реальный вход через Telegram API ----

    private void doApiLogin() {
        final String token = b.editToken.getText().toString().trim();
        if (!token.matches("\\d{6,}:[A-Za-z0-9_-]{20,}")) {
            b.tokenError.setText(R.string.login_token_bad_format);
            b.tokenError.setVisibility(View.VISIBLE);
            return;
        }
        busy = true;
        b.btnNext.setEnabled(false);
        setStatus(getString(R.string.login_token_checking));

        TgClient.callAsync(token, "getMe", null, (res, err) -> {
            busy = false;
            b.btnNext.setEnabled(true);
            if (res == null) {
                setStatus(null);
                b.tokenError.setText(getString(R.string.conn_failed, err));
                b.tokenError.setVisibility(View.VISIBLE);
                return;
            }
            String username = "bot";
            if (res.optJSONObject("result") != null) {
                username = res.optJSONObject("result").optString("username", "bot");
            }
            TgClient.saveToken(this, token);
            App.login("api://" + TgConstants.API_ID, "@" + username, App.MODE_API);
            setResult(RESULT_OK);
            finish();
        });
    }

    private void setStatus(String text) {
        if (text == null) {
            b.status.setVisibility(View.GONE);
        } else {
            b.status.setText(text);
            b.status.setVisibility(View.VISIBLE);
        }
    }

    private void clearErrorOnType(final EditText e, final View error) {
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void afterTextChanged(Editable s) { error.setVisibility(View.GONE); }
        });
    }
}
