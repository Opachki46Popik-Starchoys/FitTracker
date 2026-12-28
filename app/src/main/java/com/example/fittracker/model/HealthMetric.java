package com.example.fittracker.model;

/** Ежедневные показатели здоровья (таблица health_metrics). */
public class HealthMetric {
    public long id;
    public long userId;
    /** Дата в формате yyyy-MM-dd. */
    public String date;
    public double weight;
    public int pulse;
    public int steps;
    public double sleepHours;
    public int waterMl;
}
