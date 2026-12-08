package com.falidgram.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.falidgram.app.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;
    private String phone = "";

    @Override
    protected void onCreate(Bundle save) {
        ThemeHelper.apply(this);
        super.onCreate(save);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnNext.setOnClickListener(v -> {
            if (b.codePanel.getVisibility() == View.VISIBLE) doLogin();
            else goToCodeStep();
        });

        // анимируем появление шага кода
        b.codePanel.setVisibility(View.GONE);

        b.editPhone.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void afterTextChanged(Editable s) {
                b.phoneError.setVisibility(View.GONE);
            }
        });
        b.editCode.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int i) {}
            @Override public void afterTextChanged(Editable s) {
                b.codeError.setVisibility(View.GONE);
            }
        });
    }

    private void goToCodeStep() {
        phone = b.editPhone.getText().toString().trim();
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() < 7) {
            b.phoneError.setVisibility(View.VISIBLE);
            return;
        }
        b.phonePanel.setVisibility(View.GONE);
        b.codePanel.setVisibility(View.VISIBLE);
        b.codeTitle.setText(getString(R.string.login_code_title));
        b.codeSubtitle.setText(getString(R.string.login_code_subtitle, phone));
        b.btnNext.setText("SIGN IN");
    }

    private void doLogin() {
        String code = b.editCode.getText().toString().trim();
        if (code.length() != 5) {
            b.codeError.setVisibility(View.VISIBLE);
            return;
        }
        App.login(phone, "Falid");
        setResult(RESULT_OK);
        finish();
    }
}
