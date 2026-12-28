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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.adapter.MetricAdapter;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Вкладка «История» — список ежедневных записей показателей. */
public class HealthHistoryFragment extends Fragment implements MetricAdapter.Listener {
    private MetricAdapter adapter;
    private TextView tvEmpty;
    private Repository repo;
    private SessionManager session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_health_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = Repository.get(requireContext());
        session = new SessionManager(requireContext());
        tvEmpty = view.findViewById(R.id.tv_empty_history);
        RecyclerView rv = view.findViewById(R.id.rv_metrics);
        adapter = new MetricAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        repo.getMetrics(session.getUserId(), new Repository.Callback<List<HealthMetric>>() {
            @Override
            public void onSuccess(List<HealthMetric> result) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                adapter.submit(result);
                tvEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    @Override
    public void onDelete(HealthMetric metric) {
        repo.deleteMetric(metric.id, new Repository.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                load();
                Snackbar.make(requireView(), R.string.msg_metric_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_undo, v -> repo.saveMetric(metric,
                                new Repository.Callback<Long>() {
                                    @Override
                                    public void onSuccess(Long id) {
                                        if (isAdded()) {
                                            load();
                                        }
                                    }

                                    @Override
                                    public void onError(String message) {
                                        toast(message);
                                    }
                                }))
                        .show();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    private void toast(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }
}
