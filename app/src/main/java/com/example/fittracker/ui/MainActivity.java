package com.example.fittracker.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.fittracker.R;
import com.example.fittracker.util.SessionManager;
import com.google.android.material.navigation.NavigationBarView;

/**
 * Главный экран: контейнер фрагментов + BottomNavigationView (в портрете)
 * или NavigationRailView (в альбомной ориентации) — оба наследуют NavigationBarView.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!new SessionManager(this).isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        NavigationBarView nav = findViewById(R.id.nav_view);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment fragment;
            if (id == R.id.nav_home) {
                fragment = new HomeFragment();
            } else if (id == R.id.nav_workouts) {
                fragment = new WorkoutsFragment();
            } else if (id == R.id.nav_health) {
                fragment = new HealthFragment();
            } else {
                fragment = new ProfileFragment();
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit();
            return true;
        });

        // При повороте экрана FragmentManager сам восстановит текущий фрагмент.
        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_home);
        }
    }
}
