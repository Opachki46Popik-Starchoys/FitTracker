package com.example.fittracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.model.HomeSummary;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.SessionManager;

/** Главная вкладка: сводка за сегодня и неделю, быстрые действия. */
public class HomeFragment extends Fragment {
    private TextView tvGreeting;
    private TextView tvTodayWorkouts;
    private TextView tvTodayMinutes;
    private TextView tvTodayKcal;
    private TextView tvWeekWorkouts;
    private TextView tvWeekKcal;
    private TextView tvWeight;
    private TextView tvStepsText;
    private ProgressBar progressSteps;
    private SessionManager session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        tvGreeting = view.findViewById(R.id.tv_greeting);
        tvTodayWorkouts = view.findViewById(R.id.tv_today_workouts);
        tvTodayMinutes = view.findViewById(R.id.tv_today_minutes);
        tvTodayKcal = view.findViewById(R.id.tv_today_kcal);
        tvWeekWorkouts = view.findViewById(R.id.tv_week_workouts);
        tvWeekKcal = view.findViewById(R.id.tv_week_kcal);
        tvWeight = view.findViewById(R.id.tv_weight);
        tvStepsText = view.findViewById(R.id.tv_steps_text);
        progressSteps = view.findViewById(R.id.progress_steps);

        view.findViewById(R.id.btn_add_workout).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddWorkoutActivity.class)));
        view.findViewById(R.id.btn_add_metric).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddMetricActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        Repository.get(requireContext()).getHomeSummary(session.getUserId(),
                new Repository.Callback<HomeSummary>() {
                    @Override
                    public void onSuccess(HomeSummary s) {
                        if (isAdded() && getView() != null) {
                            bind(s);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) {
                            return;
                        }
                        // Пользователя удалили из БД — сессия недействительна.
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        session.clear();
                        Intent i = new Intent(requireContext(), LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    }
                });
    }

    private void bind(HomeSummary s) {
        tvGreeting.setText(getString(R.string.greeting, s.user.fullName));
        tvTodayWorkouts.setText(String.valueOf(s.todayWorkouts));
        tvTodayMinutes.setText(getString(R.string.minutes_value, s.todayMinutes));
        tvTodayKcal.setText(getString(R.string.kcal_value, s.todayKcal));
        tvWeekWorkouts.setText(String.valueOf(s.weekWorkouts));
        tvWeekKcal.setText(getString(R.string.kcal_value, s.weekKcal));

        HealthMetric m = s.latestMetric;
        if (m == null) {
            tvWeight.setText(R.string.no_metrics_yet);
            tvStepsText.setText(R.string.no_data);
            progressSteps.setProgress(0);
        } else {
            tvWeight.setText(getString(R.string.latest_weight, m.weight, DateFmt.toDisplay(m.date)));
            tvStepsText.setText(getString(R.string.steps_progress, m.steps, s.user.stepsGoal));
            int percent = s.user.stepsGoal > 0 ? Math.min(100, m.steps * 100 / s.user.stepsGoal) : 0;
            progressSteps.setProgress(percent);
        }
    }
}
