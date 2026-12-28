package com.example.fittracker.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.fittracker.model.User;

/** Хранит сессию пользователя и выбранную тему в SharedPreferences. */
public class SessionManager {
    private static final String PREFS = "fittracker_session";
    private static final String K_ID = "user_id";
    private static final String K_LOGIN = "login";
    private static final String K_NAME = "full_name";
    private static final String K_ROLE = "role";
    private static final String K_NIGHT = "night_mode";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(User user) {
        prefs.edit()
                .putLong(K_ID, user.id)
                .putString(K_LOGIN, user.login)
                .putString(K_NAME, user.fullName)
                .putString(K_ROLE, user.role)
                .apply();
    }

    public void clear() {
        prefs.edit().remove(K_ID).remove(K_LOGIN).remove(K_NAME).remove(K_ROLE).apply();
    }

    public boolean isLoggedIn() {
        return prefs.getLong(K_ID, -1) > 0;
    }

    public long getUserId() {
        return prefs.getLong(K_ID, -1);
    }

    public String getLogin() {
        return prefs.getString(K_LOGIN, "");
    }

    public String getFullName() {
        return prefs.getString(K_NAME, "");
    }

    public void setFullName(String name) {
        prefs.edit().putString(K_NAME, name).apply();
    }

    public String getRole() {
        return prefs.getString(K_ROLE, User.ROLE_CLIENT);
    }

    public boolean isAdmin() {
        return User.ROLE_ADMIN.equals(getRole());
    }

    public int getNightMode() {
        return prefs.getInt(K_NIGHT, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setNightMode(int mode) {
        prefs.edit().putInt(K_NIGHT, mode).apply();
    }
}
