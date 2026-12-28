package com.example.fittracker.util;

/**
 * Расчёт расхода калорий: ккал/мин упражнения * длительность * (BASE + STEP * интенсивность).
 * Интенсивность 1..5 даёт коэффициенты 0.8 ... 1.6. Калории не хранятся в БД, а вычисляются
 * (в SQL — выражением sqlExpression(), в UI — методом calc()), чтобы не дублировать данные.
 */
public final class CalorieCalculator {
    public static final double BASE = 0.6;
    public static final double STEP = 0.2;

    private CalorieCalculator() {
    }

    public static int calc(double kcalPerMin, int durationMin, int intensity) {
        if (durationMin <= 0) {
            return 0;
        }
        return (int) Math.round(kcalPerMin * durationMin * (BASE + STEP * intensity));
    }

    /** Эквивалент calc() для SQL-запросов (алиасы таблиц: w — workouts, e — exercises). */
    public static String sqlExpression() {
        return "CAST(ROUND(e.kcal_per_min * w.duration_min * (" + BASE + " + " + STEP + " * w.intensity)) AS INTEGER)";
    }
}
