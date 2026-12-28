package com.example.fittracker;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.fittracker.util.SessionManager;

/** Класс приложения: применяет сохранённую светлую/тёмную тему до создания экранов. */
public class FitApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(new SessionManager(this).getNightMode());
    }
}
