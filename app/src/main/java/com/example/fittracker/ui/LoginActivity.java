package com.example.fittracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.User;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/** Экран авторизации и регистрации (один экран, два режима). */
public class LoginActivity extends AppCompatActivity {
    private static final String STATE_REGISTER = "state_register";

    private TextInputLayout tilLogin;
    private TextInputLayout tilPassword;
    private TextInputLayout tilName;
    private TextInputEditText etLogin;
    private TextInputEditText etPassword;
    private TextInputEditText etName;
    private Button btnSubmit;
    private Button btnToggle;
    private TextView tvTitle;
    private ProgressBar progress;

    private boolean registerMode;
    private SessionManager session;
    private Repository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
        if (session.isLoggedIn()) {
            openMain();
            return;
        }
        setContentView(R.layout.activity_login);
        repo = Repository.get(this);

        tilLogin = findViewById(R.id.til_login);
        tilPassword = findViewById(R.id.til_password);
        tilName = findViewById(R.id.til_name);
        etLogin = findViewById(R.id.et_login);
        etPassword = findViewById(R.id.et_password);
        etName = findViewById(R.id.et_name);
        btnSubmit = findViewById(R.id.btn_submit);
        btnToggle = findViewById(R.id.btn_toggle);
        tvTitle = findViewById(R.id.tv_title);
        progress = findViewById(R.id.progress);

        registerMode = savedInstanceState != null && savedInstanceState.getBoolean(STATE_REGISTER);
        applyMode();

        btnSubmit.setOnClickListener(v -> submit());
        btnToggle.setOnClickListener(v -> {
            registerMode = !registerMode;
            clearErrors();
            applyMode();
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REGISTER, registerMode);
    }

    private void applyMode() {
        tilName.setVisibility(registerMode ? View.VISIBLE : View.GONE);
        tvTitle.setText(registerMode ? R.string.title_register : R.string.title_login);
        btnSubmit.setText(registerMode ? R.string.action_register : R.string.action_login);
        btnToggle.setText(registerMode ? R.string.action_to_login : R.string.action_to_register);
    }

    private void clearErrors() {
        tilLogin.setError(null);
        tilPassword.setError(null);
        tilName.setError(null);
    }

    private void submit() {
        clearErrors();
        String login = trimmed(etLogin).toLowerCase(Locale.ROOT);
        Editable pw = etPassword.getText();
        String password = pw == null ? "" : pw.toString();
        String name = trimmed(etName);

        boolean ok = true;
        if (login.isEmpty()) {
            tilLogin.setError(getString(R.string.error_empty_login));
            ok = false;
        } else if (login.length() < 3 || login.contains(" ")) {
            tilLogin.setError(getString(R.string.error_login_format));
            ok = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_empty_password));
            ok = false;
        } else if (registerMode && password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            ok = false;
        }
        if (registerMode && name.isEmpty()) {
            tilName.setError(getString(R.string.error_empty_name));
            ok = false;
        }
        if (!ok) {
            return;
        }

        setBusy(true);
        final boolean wasRegister = registerMode;
        Repository.Callback<User> callback = new Repository.Callback<User>() {
            @Override
            public void onSuccess(User user) {
                session.save(user);
                if (wasRegister) {
                    Toast.makeText(LoginActivity.this, R.string.msg_register_success, Toast.LENGTH_SHORT).show();
                }
                openMain();
            }

            @Override
            public void onError(String message) {
                setBusy(false);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        };
        if (registerMode) {
            repo.register(login, password, name, callback);
        } else {
            repo.login(login, password, callback);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        btnSubmit.setEnabled(!busy);
        btnToggle.setEnabled(!busy);
    }

    private static String trimmed(TextInputEditText et) {
        Editable e = et.getText();
        return e == null ? "" : e.toString().trim();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
