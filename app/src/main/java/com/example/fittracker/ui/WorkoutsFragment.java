package com.example.fittracker.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.adapter.WorkoutAdapter;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.Workout;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Вкладка «Тренировки»: список, поиск в реальном времени (SearchView), фильтр по категории (Spinner). */
public class WorkoutsFragment extends Fragment implements WorkoutAdapter.Listener {
    private SearchView searchView;
    private Spinner spCategory;
    private TextView tvEmpty;
    private WorkoutAdapter adapter;
    private final List<Workout> all = new ArrayList<>();
    private List<String> categoryItems;
    private Repository repo;
    private SessionManager session;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_workouts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = Repository.get(requireContext());
        session = new SessionManager(requireContext());

        searchView = view.findViewById(R.id.search_view);
        spCategory = view.findViewById(R.id.sp_category);
        tvEmpty = view.findViewById(R.id.tv_empty);
        RecyclerView rv = view.findViewById(R.id.rv_workouts);

        adapter = new WorkoutAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        categoryItems = new ArrayList<>();
        categoryItems.add(getString(R.string.all_categories));
        categoryItems.addAll(Arrays.asList(getResources().getStringArray(R.array.categories)));
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, categoryItems);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(spinnerAdapter);
        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                applyFilter();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                applyFilter();
                return true;
            }
        });

        view.findViewById(R.id.fab_add).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddWorkoutActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        repo.getWorkouts(session.getUserId(), new Repository.Callback<List<Workout>>() {
            @Override
            public void onSuccess(List<Workout> result) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                all.clear();
                all.addAll(result);
                applyFilter();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    /** Фильтрация выполняется в памяти: LIKE в SQLite не различает регистр только для латиницы. */
    private void applyFilter() {
        if (adapter == null || getView() == null) {
            return;
        }
        CharSequence q = searchView.getQuery();
        String query = q == null ? "" : q.toString().trim().toLowerCase(Locale.getDefault());
        int pos = spCategory.getSelectedItemPosition();
        String category = pos > 0 ? categoryItems.get(pos) : null;

        List<Workout> filtered = new ArrayList<>();
        for (Workout w : all) {
            if (category != null && !category.equals(w.category)) {
                continue;
            }
            if (!query.isEmpty() && !w.exerciseName.toLowerCase(Locale.getDefault()).contains(query)) {
                continue;
            }
            filtered.add(w);
        }
        adapter.submit(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onClick(Workout workout) {
        Intent i = new Intent(requireContext(), WorkoutDetailActivity.class);
        i.putExtra(WorkoutDetailActivity.EXTRA_WORKOUT_ID, workout.id);
        startActivity(i);
    }

    @Override
    public void onDelete(Workout workout) {
        repo.deleteWorkout(workout.id, new Repository.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                load();
                Snackbar.make(requireView(), R.string.msg_workout_deleted, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_undo, v -> repo.restoreWorkout(workout,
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
