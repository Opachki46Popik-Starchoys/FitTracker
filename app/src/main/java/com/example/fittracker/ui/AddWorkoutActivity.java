package com.example.fittracker.ui;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.Exercise;
import com.example.fittracker.model.Workout;
import com.example.fittracker.util.CalorieCalculator;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Форма добавления / редактирования тренировки: Spinner, DatePicker, TimePicker,
 * SeekBar интенсивности и расчёт калорий в реальном времени.
 */
public class AddWorkoutActivity extends AppCompatActivity {
    public static final String EXTRA_WORKOUT_ID = "extra_workout_id";

    private static final String STATE_DATE = "state_date";
    private static final String STATE_TIME = "state_time";
    private static final String STATE_EXERCISE = "state_exercise";

    private Spinner spExercise;
    private TextView tvDate;
    private TextView tvTime;
    private TextView tvIntensity;
    private TextView tvCalories;
    private SeekBar seekIntensity;
    private TextInputLayout tilDuration;
    private TextInputEditText etDuration;
    private TextInputEditText etNotes;
    private Button btnSave;

    private final List<Exercise> exercises = new ArrayList<>();
    private String dateIso;
    private String timeStr;
    private long editId = -1;
    private long pendingExerciseId = -1;
    private Dialog activeDialog;

    private Repository repo;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_workout);
        repo = Repository.get(this);
        session = new SessionManager(this);
        editId = getIntent().getLongExtra(EXTRA_WORKOUT_ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(editId > 0 ? R.string.title_edit_workout : R.string.title_add_workout);
        toolbar.setNavigationOnClickListener(v -> finish());

        spExercise = findViewById(R.id.sp_exercise);
        tvDate = findViewById(R.id.tv_date);
        tvTime = findViewById(R.id.tv_time);
        tvIntensity = findViewById(R.id.tv_intensity);
        tvCalories = findViewById(R.id.tv_calories);
        seekIntensity = findViewById(R.id.seek_intensity);
        tilDuration = findViewById(R.id.til_duration);
        etDuration = findViewById(R.id.et_duration);
        etNotes = findViewById(R.id.et_notes);
        btnSave = findViewById(R.id.btn_save);

        if (savedInstanceState != null) {
            dateIso = savedInstanceState.getString(STATE_DATE);
            timeStr = savedInstanceState.getString(STATE_TIME);
            pendingExerciseId = savedInstanceState.getLong(STATE_EXERCISE, -1);
        }
        if (dateIso == null) {
            dateIso = DateFmt.today();
        }
        if (timeStr == null) {
            timeStr = DateFmt.now();
        }
        showDateTime();

        seekIntensity.setMax(4);
        updateIntensityLabel();
        seekIntensity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateIntensityLabel();
                recalc();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        etDuration.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                recalc();
            }
        });
        spExercise.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recalc();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        tvDate.setOnClickListener(v -> pickDate());
        tvTime.setOnClickListener(v -> pickTime());
        btnSave.setOnClickListener(v -> save());

        loadExercises(savedInstanceState == null);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE, dateIso);
        outState.putString(STATE_TIME, timeStr);
        Exercise e = selectedExercise();
        outState.putLong(STATE_EXERCISE, e == null ? -1 : e.id);
    }

    @Override
    protected void onDestroy() {
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        super.onDestroy();
    }

    private void loadExercises(boolean firstStart) {
        repo.getExercises(new Repository.Callback<List<Exercise>>() {
            @Override
            public void onSuccess(List<Exercise> result) {
                exercises.clear();
                exercises.addAll(result);
                ArrayAdapter<Exercise> adapter = new ArrayAdapter<>(AddWorkoutActivity.this,
                        android.R.layout.simple_spinner_item, exercises);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spExercise.setAdapter(adapter);
                if (exercises.isEmpty()) {
                    btnSave.setEnabled(false);
                    Toast.makeText(AddWorkoutActivity.this, R.string.error_no_exercises, Toast.LENGTH_LONG).show();
                    return;
                }
                if (pendingExerciseId > 0) {
                    selectExercise(pendingExerciseId);
                }
                if (editId > 0 && firstStart) {
                    loadWorkoutForEdit();
                }
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AddWorkoutActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadWorkoutForEdit() {
        repo.getWorkout(editId, new Repository.Callback<Workout>() {
            @Override
            public void onSuccess(Workout w) {
                dateIso = w.date;
                timeStr = w.time;
                showDateTime();
                etDuration.setText(String.valueOf(w.durationMin));
                etNotes.setText(w.notes);
                seekIntensity.setProgress(w.intensity - 1);
                selectExercise(w.exerciseId);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AddWorkoutActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void selectExercise(long id) {
        for (int i = 0; i < exercises.size(); i++) {
            if (exercises.get(i).id == id) {
                spExercise.setSelection(i);
                return;
            }
        }
    }

    private Exercise selectedExercise() {
        int pos = spExercise.getSelectedItemPosition();
        return pos >= 0 && pos < exercises.size() ? exercises.get(pos) : null;
    }

    private void showDateTime() {
        tvDate.setText(getString(R.string.label_date_value, DateFmt.toDisplay(dateIso)));
        tvTime.setText(getString(R.string.label_time_value, timeStr));
    }

    private void updateIntensityLabel() {
        tvIntensity.setText(getString(R.string.label_intensity_value, seekIntensity.getProgress() + 1));
    }

    private void recalc() {
        Exercise e = selectedExercise();
        int calories = e == null ? 0
                : CalorieCalculator.calc(e.kcalPerMin, parseInt(text(etDuration)), seekIntensity.getProgress() + 1);
        tvCalories.setText(getString(R.string.calories_estimate, calories));
    }

    private void pickDate() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            dateIso = DateFmt.iso(y, m, d);
            showDateTime();
        }, DateFmt.year(dateIso), DateFmt.month0(dateIso), DateFmt.day(dateIso));
        activeDialog = dialog;
        dialog.show();
    }

    private void pickTime() {
        TimePickerDialog dialog = new TimePickerDialog(this, (view, h, m) -> {
            timeStr = DateFmt.time(h, m);
            showDateTime();
        }, DateFmt.hour(timeStr), DateFmt.minute(timeStr), true);
        activeDialog = dialog;
        dialog.show();
    }

    private void save() {
        tilDuration.setError(null);
        Exercise e = selectedExercise();
        if (e == null) {
            Toast.makeText(this, R.string.error_no_exercises, Toast.LENGTH_LONG).show();
            return;
        }
        String durationText = text(etDuration);
        if (durationText.isEmpty()) {
            tilDuration.setError(getString(R.string.error_empty_duration));
            return;
        }
        int duration = parseInt(durationText);
        if (duration < 1 || duration > 600) {
            tilDuration.setError(getString(R.string.error_duration_range));
            return;
        }

        Workout w = new Workout();
        w.id = editId > 0 ? editId : 0;
        w.userId = session.getUserId();
        w.exerciseId = e.id;
        w.date = dateIso;
        w.time = timeStr;
        w.durationMin = duration;
        w.intensity = seekIntensity.getProgress() + 1;
        w.notes = text(etNotes);

        btnSave.setEnabled(false);
        if (editId > 0) {
            repo.updateWorkout(w, new Repository.Callback<Boolean>() {
                @Override
                public void onSuccess(Boolean result) {
                    onSaved();
                }

                @Override
                public void onError(String message) {
                    onSaveFailed(message);
                }
            });
        } else {
            repo.insertWorkout(w, new Repository.Callback<Long>() {
                @Override
                public void onSuccess(Long result) {
                    onSaved();
                }

                @Override
                public void onError(String message) {
                    onSaveFailed(message);
                }
            });
        }
    }

    private void onSaved() {
        Toast.makeText(this, R.string.msg_workout_saved, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private void onSaveFailed(String message) {
        btnSave.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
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
}
