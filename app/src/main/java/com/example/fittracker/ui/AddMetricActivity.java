package com.example.fittracker.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Ввод ежедневных показателей здоровья: вес, пульс, шаги, сон, вода. */
public class AddMetricActivity extends AppCompatActivity {
    private static final String STATE_DATE = "state_date";

    private TextView tvDate;
    private TextInputLayout tilWeight;
    private TextInputLayout tilPulse;
    private TextInputLayout tilSteps;
    private TextInputLayout tilSleep;
    private TextInputLayout tilWater;
    private TextInputEditText etWeight;
    private TextInputEditText etPulse;
    private TextInputEditText etSteps;
    private TextInputEditText etSleep;
    private TextInputEditText etWater;
    private Button btnSave;

    private String dateIso;
    private DatePickerDialog dialog;
    private Repository repo;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_metric);
        repo = Repository.get(this);
        session = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvDate = findViewById(R.id.tv_metric_date_pick);
        tilWeight = findViewById(R.id.til_weight);
        tilPulse = findViewById(R.id.til_pulse);
        tilSteps = findViewById(R.id.til_steps);
        tilSleep = findViewById(R.id.til_sleep);
        tilWater = findViewById(R.id.til_water);
        etWeight = findViewById(R.id.et_weight);
        etPulse = findViewById(R.id.et_pulse);
        etSteps = findViewById(R.id.et_steps);
        etSleep = findViewById(R.id.et_sleep);
        etWater = findViewById(R.id.et_water);
        btnSave = findViewById(R.id.btn_save_metric);

        dateIso = savedInstanceState != null ? savedInstanceState.getString(STATE_DATE) : null;
        if (dateIso == null) {
            dateIso = DateFmt.today();
        }
        showDate();
        tvDate.setOnClickListener(v -> pickDate());
        btnSave.setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE, dateIso);
    }

    @Override
    protected void onDestroy() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        super.onDestroy();
    }

    private void showDate() {
        tvDate.setText(getString(R.string.label_date_value, DateFmt.toDisplay(dateIso)));
    }

    private void pickDate() {
        dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            dateIso = DateFmt.iso(y, m, d);
            showDate();
        }, DateFmt.year(dateIso), DateFmt.month0(dateIso), DateFmt.day(dateIso));
        // Показатели нельзя вводить «в будущее».
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void save() {
        TextInputLayout[] all = {tilWeight, tilPulse, tilSteps, tilSleep, tilWater};
        for (TextInputLayout til : all) {
            til.setError(null);
        }

        boolean ok = true;
        double weight = parseDouble(text(etWeight));
        if (text(etWeight).isEmpty()) {
            tilWeight.setError(getString(R.string.error_required));
            ok = false;
        } else if (weight < 20 || weight > 400) {
            tilWeight.setError(getString(R.string.error_weight_range));
            ok = false;
        }
        int pulse = parseInt(text(etPulse));
        if (text(etPulse).isEmpty()) {
            tilPulse.setError(getString(R.string.error_required));
            ok = false;
        } else if (pulse < 30 || pulse > 220) {
            tilPulse.setError(getString(R.string.error_pulse_range));
            ok = false;
        }
        int steps = parseInt(text(etSteps));
        if (text(etSteps).isEmpty()) {
            tilSteps.setError(getString(R.string.error_required));
            ok = false;
        } else if (steps < 0 || steps > 100000) {
            tilSteps.setError(getString(R.string.error_steps_range));
            ok = false;
        }
        double sleep = parseDouble(text(etSleep));
        if (text(etSleep).isEmpty()) {
            tilSleep.setError(getString(R.string.error_required));
            ok = false;
        } else if (sleep < 0 || sleep > 24) {
            tilSleep.setError(getString(R.string.error_sleep_range));
            ok = false;
        }
        int water = parseInt(text(etWater));
        if (text(etWater).isEmpty()) {
            tilWater.setError(getString(R.string.error_required));
            ok = false;
        } else if (water < 0 || water > 10000) {
            tilWater.setError(getString(R.string.error_water_range));
            ok = false;
        }
        if (!ok) {
            return;
        }

        HealthMetric m = new HealthMetric();
        m.userId = session.getUserId();
        m.date = dateIso;
        m.weight = weight;
        m.pulse = pulse;
        m.steps = steps;
        m.sleepHours = sleep;
        m.waterMl = water;

        btnSave.setEnabled(false);
        repo.saveMetric(m, new Repository.Callback<Long>() {
            @Override
            public void onSuccess(Long result) {
                Toast.makeText(AddMetricActivity.this, R.string.msg_metric_saved, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                btnSave.setEnabled(true);
                Toast.makeText(AddMetricActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static String text(TextInputEditText et) {
        Editable e = et.getText();
        return e == null ? "" : e.toString().trim();
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static double parseDouble(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
