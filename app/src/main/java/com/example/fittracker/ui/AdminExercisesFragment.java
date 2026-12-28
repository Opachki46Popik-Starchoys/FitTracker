package com.example.fittracker.ui;

import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracker.R;
import com.example.fittracker.adapter.ExerciseAdapter;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.Exercise;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/** Админ: справочник упражнений (CRUD). Добавление и правка — через диалог с валидацией. */
public class AdminExercisesFragment extends Fragment implements ExerciseAdapter.Listener {
    private ExerciseAdapter adapter;
    private TextView tvEmpty;
    private Repository repo;
    private AlertDialog dialog;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_exercises, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = Repository.get(requireContext());
        tvEmpty = view.findViewById(R.id.tv_empty_exercises);
        RecyclerView rv = view.findViewById(R.id.rv_exercises);
        adapter = new ExerciseAdapter(this);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
        view.findViewById(R.id.fab_add_exercise).setOnClickListener(v -> showEditor(null));
        load();
    }

    @Override
    public void onDestroyView() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        super.onDestroyView();
    }

    private void load() {
        repo.getExercises(new Repository.Callback<List<Exercise>>() {
            @Override
            public void onSuccess(List<Exercise> result) {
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
    public void onEdit(Exercise exercise) {
        showEditor(exercise);
    }

    @Override
    public void onDelete(Exercise exercise) {
        dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_exercise_title)
                .setMessage(getString(R.string.dialog_delete_exercise_message, exercise.name))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, which) ->
                        repo.deleteExercise(exercise.id, new Repository.Callback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                toast(getString(R.string.msg_exercise_deleted));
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

    /** @param existing упражнение для редактирования или null для создания нового. */
    private void showEditor(@Nullable Exercise existing) {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_exercise, null);
        TextInputLayout tilName = form.findViewById(R.id.til_ex_name);
        TextInputLayout tilMuscle = form.findViewById(R.id.til_ex_muscle);
        TextInputLayout tilKcal = form.findViewById(R.id.til_ex_kcal);
        TextInputEditText etName = form.findViewById(R.id.et_ex_name);
        TextInputEditText etMuscle = form.findViewById(R.id.et_ex_muscle);
        TextInputEditText etKcal = form.findViewById(R.id.et_ex_kcal);
        TextInputEditText etDesc = form.findViewById(R.id.et_ex_desc);
        Spinner spCategory = form.findViewById(R.id.sp_ex_category);

        String[] categories = getResources().getStringArray(R.array.categories);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, categories);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(catAdapter);

        if (existing != null) {
            etName.setText(existing.name);
            etMuscle.setText(existing.muscleGroup);
            etKcal.setText(String.valueOf(existing.kcalPerMin));
            etDesc.setText(existing.description);
            for (int i = 0; i < categories.length; i++) {
                if (categories[i].equals(existing.category)) {
                    spCategory.setSelection(i);
                }
            }
        }

        dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? R.string.dialog_add_exercise : R.string.dialog_edit_exercise)
                .setView(form)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .create();
        dialog.show();

        // Своя обработка кнопки, чтобы диалог не закрывался при ошибке валидации.
        Button save = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            tilName.setError(null);
            tilMuscle.setError(null);
            tilKcal.setError(null);
            String name = text(etName);
            String muscle = text(etMuscle);
            double kcal = parseDouble(text(etKcal));
            boolean ok = true;
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.error_required));
                ok = false;
            }
            if (muscle.isEmpty()) {
                tilMuscle.setError(getString(R.string.error_required));
                ok = false;
            }
            if (kcal < 0.5 || kcal > 30) {
                tilKcal.setError(getString(R.string.error_kcal_range));
                ok = false;
            }
            if (!ok) {
                return;
            }

            Exercise e = new Exercise();
            e.id = existing == null ? 0 : existing.id;
            e.name = name;
            e.category = categories[spCategory.getSelectedItemPosition()];
            e.muscleGroup = muscle;
            e.kcalPerMin = kcal;
            e.description = text(etDesc);

            save.setEnabled(false);
            if (existing == null) {
                repo.insertExercise(e, new Repository.Callback<Long>() {
                    @Override
                    public void onSuccess(Long result) {
                        onEditorDone();
                    }

                    @Override
                    public void onError(String message) {
                        save.setEnabled(true);
                        toast(message);
                    }
                });
            } else {
                repo.updateExercise(e, new Repository.Callback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean result) {
                        onEditorDone();
                    }

                    @Override
                    public void onError(String message) {
                        save.setEnabled(true);
                        toast(message);
                    }
                });
            }
        });
    }

    private void onEditorDone() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        toast(getString(R.string.msg_exercise_saved));
        if (isAdded()) {
            load();
        }
    }

    private static String text(TextInputEditText et) {
        Editable e = et.getText();
        return e == null ? "" : e.toString().trim();
    }

    private static double parseDouble(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void toast(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }
}
