package com.example.fittracker.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.SessionManager;
import com.example.fittracker.view.BarChartView;

import java.util.ArrayList;
import java.util.List;

/** Вкладка «Статистика»: средние значения и диаграммы веса и шагов за последние 14 записей. */
public class HealthStatsFragment extends Fragment {
    private static final int CHART_DAYS = 14;

    private TextView tvEmpty;
    private View content;
    private TextView tvAvgWeight;
    private TextView tvWeightChange;
    private TextView tvAvgPulse;
    private TextView tvAvgSteps;
    private TextView tvAvgSleep;
    private TextView tvAvgWater;
    private BarChartView chartWeight;
    private BarChartView chartSteps;
    private SessionManager session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_health_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        tvEmpty = view.findViewById(R.id.tv_empty_stats);
        content = view.findViewById(R.id.stats_content);
        tvAvgWeight = view.findViewById(R.id.tv_avg_weight);
        tvWeightChange = view.findViewById(R.id.tv_weight_change);
        tvAvgPulse = view.findViewById(R.id.tv_avg_pulse);
        tvAvgSteps = view.findViewById(R.id.tv_avg_steps);
        tvAvgSleep = view.findViewById(R.id.tv_avg_sleep);
        tvAvgWater = view.findViewById(R.id.tv_avg_water);
        chartWeight = view.findViewById(R.id.chart_weight);
        chartSteps = view.findViewById(R.id.chart_steps);
    }

    @Override
    public void onResume() {
        super.onResume();
        Repository.get(requireContext()).getMetrics(session.getUserId(),
                new Repository.Callback<List<HealthMetric>>() {
                    @Override
                    public void onSuccess(List<HealthMetric> result) {
                        if (isAdded() && getView() != null) {
                            bind(result);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (isAdded()) {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    /** @param list записи от новых к старым (так их возвращает Repository). */
    private void bind(List<HealthMetric> list) {
        boolean empty = list.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        content.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            return;
        }

        double weight = 0;
        double pulse = 0;
        double steps = 0;
        double sleep = 0;
        double water = 0;
        for (HealthMetric m : list) {
            weight += m.weight;
            pulse += m.pulse;
            steps += m.steps;
            sleep += m.sleepHours;
            water += m.waterMl;
        }
        int n = list.size();
        tvAvgWeight.setText(getString(R.string.avg_weight, weight / n));
        tvAvgPulse.setText(getString(R.string.pulse_value, (int) Math.round(pulse / n)));
        tvAvgSteps.setText(getString(R.string.steps_value, (int) Math.round(steps / n)));
        tvAvgSleep.setText(getString(R.string.sleep_value, sleep / n));
        tvAvgWater.setText(getString(R.string.water_value, (int) Math.round(water / n)));

        // Изменение веса: последняя запись минус первая (list[0] — самая новая).
        double change = list.get(0).weight - list.get(n - 1).weight;
        tvWeightChange.setText(getString(R.string.weight_change, change));

        List<Float> weights = new ArrayList<>();
        List<Float> stepValues = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int from = Math.min(n, CHART_DAYS) - 1;
        for (int i = from; i >= 0; i--) {
            HealthMetric m = list.get(i);
            weights.add((float) m.weight);
            stepValues.add((float) m.steps);
            labels.add(DateFmt.toShort(m.date));
        }
        chartWeight.setData(weights, labels, true);
        chartSteps.setData(stepValues, labels, false);
    }
}
