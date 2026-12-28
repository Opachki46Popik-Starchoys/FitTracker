package com.example.fittracker.ui;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.example.fittracker.R;
import com.example.fittracker.db.Repository;
import com.example.fittracker.model.HomeSummary;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

/** Вкладка «Профиль»: редактирование данных, ИМТ, переключатель темы, выход, вход в админ-панель. */
public class ProfileFragment extends Fragment {
    private TextInputLayout tilName;
    private TextInputLayout tilHeight;
    private TextInputLayout tilGoalWeight;
    private TextInputLayout tilStepsGoal;
    private TextInputEditText etName;
    private TextInputEditText etHeight;
    private TextInputEditText etGoalWeight;
    private TextInputEditText etStepsGoal;
    private TextView tvBmi;
    private SessionManager session;
    private Repository repo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        repo = Repository.get(requireContext());

        tilName = view.findViewById(R.id.til_profile_name);
        tilHeight = view.findViewById(R.id.til_height);
        tilGoalWeight = view.findViewById(R.id.til_goal_weight);
        tilStepsGoal = view.findViewById(R.id.til_steps_goal);
        etName = view.findViewById(R.id.et_profile_name);
        etHeight = view.findViewById(R.id.et_height);
        etGoalWeight = view.findViewById(R.id.et_goal_weight);
        etStepsGoal = view.findViewById(R.id.et_steps_goal);
        tvBmi = view.findViewById(R.id.tv_bmi);

        ((TextView) view.findViewById(R.id.tv_profile_login))
                .setText(getString(R.string.profile_login, session.getLogin()));
        ((TextView) view.findViewById(R.id.tv_profile_role)).setText(getString(R.string.profile_role,
                getString(session.isAdmin() ? R.string.role_admin : R.string.role_client)));

        view.findViewById(R.id.btn_save_profile).setOnClickListener(v -> save());
        view.findViewById(R.id.btn_logout).setOnClickListener(v -> logout());

        View btnAdmin = view.findViewById(R.id.btn_admin);
        btnAdmin.setVisibility(session.isAdmin() ? View.VISIBLE : View.GONE);
        btnAdmin.setOnClickListener(v -> startActivity(new Intent(requireContext(), AdminActivity.class)));

        // Переключатель темы: сначала выставляем состояние, потом вешаем слушатель.
        SwitchMaterial switchDark = view.findViewById(R.id.switch_dark);
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        switchDark.setChecked(uiMode == Configuration.UI_MODE_NIGHT_YES);
        switchDark.setOnCheckedChangeListener((button, checked) -> {
            int mode = checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
            session.setNightMode(mode);
            AppCompatDelegate.setDefaultNightMode(mode);
        });

        loadProfile(savedInstanceState == null);
    }

    /** @param fillFields false после поворота экрана: поля ввода уже восстановлены системой. */
    private void loadProfile(boolean fillFields) {
        repo.getHomeSummary(session.getUserId(), new Repository.Callback<HomeSummary>() {
            @Override
            public void onSuccess(HomeSummary s) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                if (fillFields) {
                    etName.setText(s.user.fullName);
                    etHeight.setText(String.valueOf(s.user.heightCm));
                    etGoalWeight.setText(String.format(Locale.US, "%.1f", s.user.goalWeight));
                    etStepsGoal.setText(String.valueOf(s.user.stepsGoal));
                }
                if (s.latestMetric != null && s.user.heightCm > 0) {
                    double h = s.user.heightCm / 100.0;
                    tvBmi.setText(getString(R.string.bmi_value, s.latestMetric.weight / (h * h)));
                } else {
                    tvBmi.setText(R.string.bmi_unknown);
                }
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    private void save() {
        tilName.setError(null);
        tilHeight.setError(null);
        tilGoalWeight.setError(null);
        tilStepsGoal.setError(null);

        String name = text(etName);
        boolean ok = true;
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.error_empty_name));
            ok = false;
        }
        int height = parseInt(text(etHeight));
        if (height < 100 || height > 250) {
            tilHeight.setError(getString(R.string.error_height_range));
            ok = false;
        }
        double goalWeight = parseDouble(text(etGoalWeight));
        if (goalWeight < 30 || goalWeight > 300) {
            tilGoalWeight.setError(getString(R.string.error_weight_range));
            ok = false;
        }
        int stepsGoal = parseInt(text(etStepsGoal));
        if (stepsGoal < 1000 || stepsGoal > 50000) {
            tilStepsGoal.setError(getString(R.string.error_steps_goal_range));
            ok = false;
        }
        if (!ok) {
            return;
        }

        repo.updateProfile(session.getUserId(), name, height, goalWeight, stepsGoal,
                new Repository.Callback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean result) {
                        session.setFullName(name);
                        toast(getString(R.string.msg_profile_saved));
                        if (isAdded() && getView() != null) {
                            loadProfile(false);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        toast(message);
                    }
                });
    }

    private void logout() {
        session.clear();
        Intent i = new Intent(requireContext(), LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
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

    private void toast(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        }
    }
}
