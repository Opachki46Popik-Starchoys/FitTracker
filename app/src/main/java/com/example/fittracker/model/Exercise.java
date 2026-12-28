package com.example.fittracker.model;

/** Упражнение из справочника (таблица exercises). */
public class Exercise {
    public long id;
    public String name;
    public String category;
    public String muscleGroup;
    public double kcalPerMin;
    public String description;

    /** Используется ArrayAdapter для отображения в Spinner. */
    @Override
    public String toString() {
        return name;
    }
}
