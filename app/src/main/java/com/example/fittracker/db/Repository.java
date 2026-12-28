package com.example.fittracker.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;

import com.example.fittracker.R;
import com.example.fittracker.model.Exercise;
import com.example.fittracker.model.HealthMetric;
import com.example.fittracker.model.HomeSummary;
import com.example.fittracker.model.User;
import com.example.fittracker.model.Workout;
import com.example.fittracker.util.CalorieCalculator;
import com.example.fittracker.util.DateFmt;
import com.example.fittracker.util.Hasher;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Паттерн Repository: единственное место, где пишутся SQL-запросы.
 * Все операции выполняются в фоновом потоке (однопоточный ExecutorService),
 * результат возвращается в главный поток через Callback.
 */
public class Repository {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    /** Ошибка бизнес-логики с уже готовым текстом для пользователя. */
    private static class AppException extends Exception {
        AppException(String message) {
            super(message);
        }
    }

    private static final String USER_SELECT =
            "SELECT u._id, u.login, u.full_name, u.role, u.height_cm, u.goal_weight, u.steps_goal, u.created_at, "
                    + "(SELECT COUNT(*) FROM workouts w WHERE w.user_id = u._id) AS wc FROM users u";

    private static final String EXERCISE_SELECT =
            "SELECT _id, name, category, muscle_group, kcal_per_min, description FROM exercises";

    private static final String WORKOUT_SELECT =
            "SELECT w._id, w.user_id, w.exercise_id, w.workout_date, w.start_time, w.duration_min, w.intensity, "
                    + "w.notes, e.name, e.category, e.muscle_group, e.description, "
                    + CalorieCalculator.sqlExpression() + " AS calories "
                    + "FROM workouts w JOIN exercises e ON e._id = w.exercise_id";

    private static final String METRIC_SELECT =
            "SELECT _id, user_id, metric_date, weight, pulse, steps, sleep_hours, water_ml FROM health_metrics";

    private static Repository instance;

    private final Context app;
    private final DbHelper helper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static synchronized Repository get(Context context) {
        if (instance == null) {
            instance = new Repository(context.getApplicationContext());
        }
        return instance;
    }

    private Repository(Context context) {
        this.app = context;
        this.helper = new DbHelper(context);
    }

    /** Запускает задание в фоне и возвращает результат (или текст ошибки) в главном потоке. */
    private <T> void run(Callable<T> job, Callback<T> callback) {
        executor.execute(() -> {
            T result = null;
            String error = null;
            try {
                result = job.call();
            } catch (AppException e) {
                error = e.getMessage();
            } catch (Exception e) {
                error = app.getString(R.string.error_db, String.valueOf(e.getMessage()));
            }
            final T finalResult = result;
            final String finalError = error;
            mainHandler.post(() -> {
                if (callback == null) {
                    return;
                }
                if (finalError != null) {
                    callback.onError(finalError);
                } else {
                    callback.onSuccess(finalResult);
                }
            });
        });
    }

    // ================================================================ пользователи

    public void login(String login, String password, Callback<User> callback) {
        run(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            try (Cursor c = db.rawQuery(USER_SELECT + " WHERE u.login = ? AND u.password_hash = ?",
                    new String[]{login, Hasher.hash(login, password)})) {
                if (c.moveToFirst()) {
                    return readUser(c);
                }
            }
            throw new AppException(app.getString(R.string.error_wrong_credentials));
        }, callback);
    }

    public void register(String login, String password, String fullName, Callback<User> callback) {
        run(() -> {
            SQLiteDatabase db = helper.getWritableDatabase();
            ContentValues v = new ContentValues();
            v.put("login", login);
            v.put("password_hash", Hasher.hash(login, password));
            v.put("full_name", fullName);
            v.put("role", User.ROLE_CLIENT);
            v.put("created_at", DateFmt.today());
            long id = db.insert("users", null, v);
            if (id == -1) {
                throw new AppException(app.getString(R.string.error_login_taken));
            }
            return findUser(db, id);
        }, callback);
    }

    public void updateProfile(long userId, String fullName, int heightCm, double goalWeight, int stepsGoal,
                              Callback<Boolean> callback) {
        run(() -> {
            ContentValues v = new ContentValues();
            v.put("full_name", fullName);
            v.put("height_cm", heightCm);
            v.put("goal_weight", goalWeight);
            v.put("steps_goal", stepsGoal);
            return helper.getWritableDatabase().update("users", v, "_id = ?", args(userId)) > 0;
        }, callback);
    }

    public void getUsers(Callback<List<User>> callback) {
        run(() -> {
            List<User> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery(USER_SELECT + " ORDER BY u.role, u.full_name", null)) {
                while (c.moveToNext()) {
                    list.add(readUser(c));
                }
            }
            return list;
        }, callback);
    }

    public void setUserRole(long userId, String role, Callback<Boolean> callback) {
        run(() -> {
            ContentValues v = new ContentValues();
            v.put("role", role);
            return helper.getWritableDatabase().update("users", v, "_id = ?", args(userId)) > 0;
        }, callback);
    }

    /** Удаляет пользователя; его тренировки и показатели удаляются каскадом (ON DELETE CASCADE). */
    public void deleteUser(long userId, Callback<Boolean> callback) {
        run(() -> helper.getWritableDatabase().delete("users", "_id = ?", args(userId)) > 0, callback);
    }

    // ================================================================ упражнения (справочник)

    public void getExercises(Callback<List<Exercise>> callback) {
        run(() -> {
            List<Exercise> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery(EXERCISE_SELECT + " ORDER BY category, name", null)) {
                while (c.moveToNext()) {
                    list.add(readExercise(c));
                }
            }
            return list;
        }, callback);
    }

    public void insertExercise(Exercise e, Callback<Long> callback) {
        run(() -> {
            long id = helper.getWritableDatabase().insert("exercises", null, exerciseValues(e));
            if (id == -1) {
                throw new AppException(app.getString(R.string.error_exercise_name_taken));
            }
            return id;
        }, callback);
    }

    public void updateExercise(Exercise e, Callback<Boolean> callback) {
        run(() -> {
            try {
                return helper.getWritableDatabase().update("exercises", exerciseValues(e), "_id = ?", args(e.id)) > 0;
            } catch (SQLiteConstraintException ex) {
                throw new AppException(app.getString(R.string.error_exercise_name_taken));
            }
        }, callback);
    }

    /** Нельзя удалить упражнение, которое используется в тренировках (ON DELETE RESTRICT). */
    public void deleteExercise(long id, Callback<Boolean> callback) {
        run(() -> {
            try {
                return helper.getWritableDatabase().delete("exercises", "_id = ?", args(id)) > 0;
            } catch (SQLiteConstraintException ex) {
                throw new AppException(app.getString(R.string.error_exercise_in_use));
            }
        }, callback);
    }

    // ================================================================ тренировки

    public void getWorkouts(long userId, Callback<List<Workout>> callback) {
        run(() -> {
            List<Workout> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery(
                    WORKOUT_SELECT + " WHERE w.user_id = ? ORDER BY w.workout_date DESC, w.start_time DESC",
                    args(userId))) {
                while (c.moveToNext()) {
                    list.add(readWorkout(c));
                }
            }
            return list;
        }, callback);
    }

    public void getWorkout(long id, Callback<Workout> callback) {
        run(() -> {
            try (Cursor c = helper.getReadableDatabase().rawQuery(WORKOUT_SELECT + " WHERE w._id = ?", args(id))) {
                if (c.moveToFirst()) {
                    return readWorkout(c);
                }
            }
            throw new AppException(app.getString(R.string.error_workout_not_found));
        }, callback);
    }

    public void insertWorkout(Workout w, Callback<Long> callback) {
        run(() -> helper.getWritableDatabase().insertOrThrow("workouts", null, workoutValues(w, false)), callback);
    }

    /** Возвращает удалённую тренировку (отмена удаления) с прежним идентификатором. */
    public void restoreWorkout(Workout w, Callback<Long> callback) {
        run(() -> helper.getWritableDatabase().insertOrThrow("workouts", null, workoutValues(w, true)), callback);
    }

    public void updateWorkout(Workout w, Callback<Boolean> callback) {
        run(() -> helper.getWritableDatabase().update("workouts", workoutValues(w, false), "_id = ?", args(w.id)) > 0,
                callback);
    }

    public void deleteWorkout(long id, Callback<Boolean> callback) {
        run(() -> helper.getWritableDatabase().delete("workouts", "_id = ?", args(id)) > 0, callback);
    }

    // ================================================================ показатели здоровья

    public void getMetrics(long userId, Callback<List<HealthMetric>> callback) {
        run(() -> {
            List<HealthMetric> list = new ArrayList<>();
            try (Cursor c = helper.getReadableDatabase().rawQuery(
                    METRIC_SELECT + " WHERE user_id = ? ORDER BY metric_date DESC", args(userId))) {
                while (c.moveToNext()) {
                    list.add(readMetric(c));
                }
            }
            return list;
        }, callback);
    }

    /** Одна запись на день: при повторном вводе за ту же дату запись заменяется (UNIQUE user_id + metric_date). */
    public void saveMetric(HealthMetric m, Callback<Long> callback) {
        run(() -> {
            ContentValues v = new ContentValues();
            v.put("user_id", m.userId);
            v.put("metric_date", m.date);
            v.put("weight", m.weight);
            v.put("pulse", m.pulse);
            v.put("steps", m.steps);
            v.put("sleep_hours", m.sleepHours);
            v.put("water_ml", m.waterMl);
            return helper.getWritableDatabase().insertWithOnConflict(
                    "health_metrics", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        }, callback);
    }

    public void deleteMetric(long id, Callback<Boolean> callback) {
        run(() -> helper.getWritableDatabase().delete("health_metrics", "_id = ?", args(id)) > 0, callback);
    }

    // ================================================================ сводка

    public void getHomeSummary(long userId, Callback<HomeSummary> callback) {
        run(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            HomeSummary s = new HomeSummary();
            s.user = findUser(db, userId);
            if (s.user == null) {
                throw new AppException(app.getString(R.string.error_user_not_found));
            }
            String sum = CalorieCalculator.sqlExpression();
            String base = "SELECT COUNT(*), COALESCE(SUM(w.duration_min), 0), COALESCE(SUM(" + sum + "), 0) "
                    + "FROM workouts w JOIN exercises e ON e._id = w.exercise_id WHERE w.user_id = ? ";

            try (Cursor c = db.rawQuery(base + "AND w.workout_date = ?",
                    new String[]{String.valueOf(userId), DateFmt.today()})) {
                if (c.moveToFirst()) {
                    s.todayWorkouts = c.getInt(0);
                    s.todayMinutes = c.getInt(1);
                    s.todayKcal = c.getInt(2);
                }
            }
            try (Cursor c = db.rawQuery(base + "AND w.workout_date BETWEEN ? AND ?",
                    new String[]{String.valueOf(userId), DateFmt.daysAgo(6), DateFmt.today()})) {
                if (c.moveToFirst()) {
                    s.weekWorkouts = c.getInt(0);
                    s.weekKcal = c.getInt(2);
                }
            }
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM workouts WHERE user_id = ?", args(userId))) {
                if (c.moveToFirst()) {
                    s.totalWorkouts = c.getInt(0);
                }
            }
            try (Cursor c = db.rawQuery(METRIC_SELECT + " WHERE user_id = ? ORDER BY metric_date DESC LIMIT 1",
                    args(userId))) {
                if (c.moveToFirst()) {
                    s.latestMetric = readMetric(c);
                }
            }
            return s;
        }, callback);
    }

    // ================================================================ вспомогательные методы

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }

    private static User findUser(SQLiteDatabase db, long id) {
        try (Cursor c = db.rawQuery(USER_SELECT + " WHERE u._id = ?", args(id))) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    private static User readUser(Cursor c) {
        User u = new User();
        u.id = c.getLong(0);
        u.login = c.getString(1);
        u.fullName = c.getString(2);
        u.role = c.getString(3);
        u.heightCm = c.getInt(4);
        u.goalWeight = c.getDouble(5);
        u.stepsGoal = c.getInt(6);
        u.createdAt = c.getString(7);
        u.workoutsCount = c.getInt(8);
        return u;
    }

    private static Exercise readExercise(Cursor c) {
        Exercise e = new Exercise();
        e.id = c.getLong(0);
        e.name = c.getString(1);
        e.category = c.getString(2);
        e.muscleGroup = c.getString(3);
        e.kcalPerMin = c.getDouble(4);
        e.description = c.getString(5);
        return e;
    }

    private static Workout readWorkout(Cursor c) {
        Workout w = new Workout();
        w.id = c.getLong(0);
        w.userId = c.getLong(1);
        w.exerciseId = c.getLong(2);
        w.date = c.getString(3);
        w.time = c.getString(4);
        w.durationMin = c.getInt(5);
        w.intensity = c.getInt(6);
        w.notes = c.getString(7);
        w.exerciseName = c.getString(8);
        w.category = c.getString(9);
        w.muscleGroup = c.getString(10);
        w.exerciseDescription = c.getString(11);
        w.calories = c.getInt(12);
        return w;
    }

    private static HealthMetric readMetric(Cursor c) {
        HealthMetric m = new HealthMetric();
        m.id = c.getLong(0);
        m.userId = c.getLong(1);
        m.date = c.getString(2);
        m.weight = c.getDouble(3);
        m.pulse = c.getInt(4);
        m.steps = c.getInt(5);
        m.sleepHours = c.getDouble(6);
        m.waterMl = c.getInt(7);
        return m;
    }

    private static ContentValues exerciseValues(Exercise e) {
        ContentValues v = new ContentValues();
        v.put("name", e.name);
        v.put("category", e.category);
        v.put("muscle_group", e.muscleGroup);
        v.put("kcal_per_min", e.kcalPerMin);
        v.put("description", e.description);
        return v;
    }

    private static ContentValues workoutValues(Workout w, boolean withId) {
        ContentValues v = new ContentValues();
        if (withId) {
            v.put("_id", w.id);
        }
        v.put("user_id", w.userId);
        v.put("exercise_id", w.exerciseId);
        v.put("workout_date", w.date);
        v.put("start_time", w.time);
        v.put("duration_min", w.durationMin);
        v.put("intensity", w.intensity);
        v.put("notes", w.notes);
        return v;
    }
}
