package com.example.fittracker.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.fittracker.R;
import com.example.fittracker.model.User;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.Hasher;

import java.util.Locale;
import java.util.Random;

/**
 * Создание и обновление версий БД SQLite.
 *
 * Схема (4 связанные таблицы):
 *   users(1) ──< workouts >── (1)exercises
 *   users(1) ──< health_metrics
 */
public class DbHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "fittracker.db";
    public static final int DB_VERSION = 1;

    private final Context context;

    public DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.context = context.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Без этого SQLite не проверяет внешние ключи.
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "login TEXT NOT NULL UNIQUE, "
                + "password_hash TEXT NOT NULL, "
                + "full_name TEXT NOT NULL, "
                + "role TEXT NOT NULL DEFAULT 'client', "
                + "height_cm INTEGER NOT NULL DEFAULT 170, "
                + "goal_weight REAL NOT NULL DEFAULT 65, "
                + "steps_goal INTEGER NOT NULL DEFAULT 8000, "
                + "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE exercises ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL UNIQUE, "
                + "category TEXT NOT NULL, "
                + "muscle_group TEXT NOT NULL, "
                + "kcal_per_min REAL NOT NULL, "
                + "description TEXT)");

        db.execSQL("CREATE TABLE workouts ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "exercise_id INTEGER NOT NULL, "
                + "workout_date TEXT NOT NULL, "
                + "start_time TEXT NOT NULL, "
                + "duration_min INTEGER NOT NULL CHECK (duration_min > 0), "
                + "intensity INTEGER NOT NULL CHECK (intensity BETWEEN 1 AND 5), "
                + "notes TEXT, "
                + "FOREIGN KEY (user_id) REFERENCES users(_id) ON DELETE CASCADE, "
                + "FOREIGN KEY (exercise_id) REFERENCES exercises(_id) ON DELETE RESTRICT)");

        db.execSQL("CREATE TABLE health_metrics ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "metric_date TEXT NOT NULL, "
                + "weight REAL NOT NULL, "
                + "pulse INTEGER NOT NULL, "
                + "steps INTEGER NOT NULL, "
                + "sleep_hours REAL NOT NULL, "
                + "water_ml INTEGER NOT NULL, "
                + "UNIQUE (user_id, metric_date), "
                + "FOREIGN KEY (user_id) REFERENCES users(_id) ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX idx_workouts_user_date ON workouts(user_id, workout_date)");
        db.execSQL("CREATE INDEX idx_metrics_user_date ON health_metrics(user_id, metric_date)");

        seed(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Простая стратегия обновления для учебного проекта: пересоздать таблицы.
        db.execSQL("DROP TABLE IF EXISTS workouts");
        db.execSQL("DROP TABLE IF EXISTS health_metrics");
        db.execSQL("DROP TABLE IF EXISTS exercises");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    // ---------------------------------------------------------------- демо-данные

    private void seed(SQLiteDatabase db) {
        long adminId = insertUser(db, "admin", "admin123",
                context.getString(R.string.seed_admin_name), User.ROLE_ADMIN, 175, 70, 10000);
        long annaId = insertUser(db, "anna", "user123",
                context.getString(R.string.seed_user_anna), User.ROLE_CLIENT, 168, 62, 9000);
        long ivanId = insertUser(db, "ivan", "user123",
                context.getString(R.string.seed_user_ivan), User.ROLE_CLIENT, 180, 78, 8000);

        String[] categories = context.getResources().getStringArray(R.array.categories);
        String[] rows = context.getResources().getStringArray(R.array.seed_exercises);
        for (String row : rows) {
            // Формат строки: название|номер категории|группа мышц|ккал в минуту|описание
            String[] p = row.split("\\|");
            ContentValues v = new ContentValues();
            v.put("name", p[0]);
            v.put("category", categories[Integer.parseInt(p[1])]);
            v.put("muscle_group", p[2]);
            v.put("kcal_per_min", Double.parseDouble(p[3]));
            v.put("description", p[4]);
            db.insert("exercises", null, v);
        }

        Random rnd = new Random(42);
        seedWorkouts(db, annaId, 35, rnd, rows.length);
        seedWorkouts(db, ivanId, 12, rnd, rows.length);
        seedWorkouts(db, adminId, 5, rnd, rows.length);
        seedMetrics(db, annaId, 30, rnd);
        seedMetrics(db, ivanId, 14, rnd);
    }

    private long insertUser(SQLiteDatabase db, String login, String password, String name,
                            String role, int height, double goalWeight, int stepsGoal) {
        ContentValues v = new ContentValues();
        v.put("login", login);
        v.put("password_hash", Hasher.hash(login, password));
        v.put("full_name", name);
        v.put("role", role);
        v.put("height_cm", height);
        v.put("goal_weight", goalWeight);
        v.put("steps_goal", stepsGoal);
        v.put("created_at", DateFmt.today());
        return db.insert("users", null, v);
    }

    private void seedWorkouts(SQLiteDatabase db, long userId, int count, Random rnd, int exerciseCount) {
        for (int i = 0; i < count; i++) {
            ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("exercise_id", 1 + rnd.nextInt(exerciseCount));
            v.put("workout_date", DateFmt.daysAgo((int) (i * 1.2)));
            v.put("start_time", String.format(Locale.US, "%02d:%02d", 7 + rnd.nextInt(13), rnd.nextInt(4) * 15));
            v.put("duration_min", 20 + rnd.nextInt(8) * 5);
            v.put("intensity", 1 + rnd.nextInt(5));
            v.put("notes", "");
            db.insert("workouts", null, v);
        }
    }

    private void seedMetrics(SQLiteDatabase db, long userId, int days, Random rnd) {
        for (int d = 0; d < days; d++) {
            double weight = 82.0 - 0.1 * (days - 1 - d) + (rnd.nextInt(5) - 2) * 0.1;
            ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("metric_date", DateFmt.daysAgo(d));
            v.put("weight", Math.round(weight * 10) / 10.0);
            v.put("pulse", 58 + rnd.nextInt(12));
            v.put("steps", 4000 + rnd.nextInt(9000));
            v.put("sleep_hours", 5.5 + rnd.nextInt(7) * 0.5);
            v.put("water_ml", 1200 + rnd.nextInt(8) * 200);
            db.insert("health_metrics", null, v);
        }
    }
}
