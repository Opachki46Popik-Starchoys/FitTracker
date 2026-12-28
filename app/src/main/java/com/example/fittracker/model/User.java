package com.example.fittracker.model;

/** Пользователь приложения (таблица users). */
public class User {
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_CLIENT = "client";

    public long id;
    public String login;
    public String fullName;
    public String role;
    public int heightCm;
    public double goalWeight;
    public int stepsGoal;
    public String createdAt;
    /** Вычисляемое поле: количество тренировок пользователя (для панели администратора). */
    public int workoutsCount;

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }
}
