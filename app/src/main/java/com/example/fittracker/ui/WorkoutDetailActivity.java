package com.example.fittracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.Workout;
import com.example.fittracker.util.DateFmt;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Экран деталей тренировки: информация об упражнении, расчёт калорий, редактирование и удаление. */
public class WorkoutDetailActivity extends AppCompatActivity {
    public static final String EXTRA_WORKOUT_ID = "extra_detail_workout_id";

    private TextView tvName;
    private TextView tvCategory;
    private TextView tvMuscle;
    private TextView tvDescription;
    private TextView tvDateTime;
    private TextView tvDuration;
    private TextView tvIntensity;
    private TextView tvCalories;
    private TextView tvNotes;

    private long workoutId;
    private Repository repo;
    private AlertDialog dialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_workout_detail);
        repo = Repository.get(this);
        workoutId = getIntent().getLongExtra(EXTRA_WORKOUT_ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvName = findViewById(R.id.tv_detail_name);
        tvCategory = findViewById(R.id.tv_detail_category);
        tvMuscle = findViewById(R.id.tv_detail_muscle);
        tvDescription = findViewById(R.id.tv_detail_description);
        tvDateTime = findViewById(R.id.tv_detail_datetime);
        tvDuration = findViewById(R.id.tv_detail_duration);
        tvIntensity = findViewById(R.id.tv_detail_intensity);
        tvCalories = findViewById(R.id.tv_detail_calories);
        tvNotes = findViewById(R.id.tv_detail_notes);

        findViewById(R.id.btn_edit).setOnClickListener(v -> {
            Intent i = new Intent(this, AddWorkoutActivity.class);
            i.putExtra(AddWorkoutActivity.EXTRA_WORKOUT_ID, workoutId);
            startActivity(i);
        });
        findViewById(R.id.btn_delete).setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        repo.getWorkout(workoutId, new Repository.Callback<Workout>() {
            @Override
            public void onSuccess(Workout w) {
                bind(w);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(WorkoutDetailActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        super.onDestroy();
    }

    private void bind(Workout w) {
        tvName.setText(w.exerciseName);
        tvCategory.setText(getString(R.string.detail_category, w.category));
        tvMuscle.setText(getString(R.string.detail_muscle, w.muscleGroup));
        tvDescription.setText(w.exerciseDescription == null || w.exerciseDescription.isEmpty()
                ? getString(R.string.no_description) : w.exerciseDescription);
        tvDateTime.setText(getString(R.string.workout_date_time, DateFmt.toDisplay(w.date), w.time));
        tvDuration.setText(getString(R.string.minutes_value, w.durationMin));
        tvIntensity.setText(getString(R.string.detail_intensity, w.intensity));
        tvCalories.setText(getString(R.string.kcal_value, w.calories));
        tvNotes.setText(w.notes == null || w.notes.isEmpty() ? getString(R.string.no_notes) : w.notes);
    }

    private void confirmDelete() {
        dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_workout_title)
                .setMessage(R.string.dialog_delete_workout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, which) ->
                        repo.deleteWorkout(workoutId, new Repository.Callback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                Toast.makeText(WorkoutDetailActivity.this, R.string.msg_workout_deleted,
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                Toast.makeText(WorkoutDetailActivity.this, message, Toast.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }
}
