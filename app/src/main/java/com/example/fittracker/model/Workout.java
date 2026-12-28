package com.example.fittracker.model;

/** Тренировка пользователя (таблица workouts + данные упражнения из JOIN). */
public class Workout {
    public long id;
    public long userId;
    public long exerciseId;
    /** Дата в формате yyyy-MM-dd. */
    public String date;
    /** Время начала в формате HH:mm. */
    public String time;
    public int durationMin;
    /** Интенсивность от 1 до 5. */
    public int intensity;
    public String notes;

    // Поля ниже заполняются запросом с JOIN и не хранятся в таблице workouts.
    public String exerciseName;
    public String category;
    public String muscleGroup;
    public String exerciseDescription;
    /** Расчётное значение: kcal_per_min * длительность * коэффициент интенсивности. */
    public int calories;
}
