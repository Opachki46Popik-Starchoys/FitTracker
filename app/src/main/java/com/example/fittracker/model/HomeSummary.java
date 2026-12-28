package com.example.fittracker.model;

/** Сводка для главного экрана: за сегодня, за неделю и последние показатели. */
public class HomeSummary {
    public User user;
    public int todayWorkouts;
    public int todayMinutes;
    public int todayKcal;
    public int weekWorkouts;
    public int weekKcal;
    public int totalWorkouts;
    /** Последняя запись показателей или null, если записей ещё нет. */
    public HealthMetric latestMetric;
}
