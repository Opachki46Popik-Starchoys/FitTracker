# База данных

Файл БД: `fittracker.db`, версия схемы 1. Создаётся при первом обращении в `DbHelper.onCreate()`. Там же загружаются демо-данные. Внешние ключи включаются в `onConfigure()` (`setForeignKeyConstraintsEnabled(true)`), без этого SQLite их не проверяет.

## Связи

```
users (1) ────< workouts >──── (1) exercises
users (1) ────< health_metrics
```

## Таблицы

### users — пользователи

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| _id | INTEGER | PK, AUTOINCREMENT | идентификатор |
| login | TEXT | NOT NULL, UNIQUE | логин (в нижнем регистре) |
| password_hash | TEXT | NOT NULL | SHA-256 от «логин:пароль» |
| full_name | TEXT | NOT NULL | имя и фамилия |
| role | TEXT | NOT NULL, по умолчанию `client` | `client` или `admin` |
| height_cm | INTEGER | NOT NULL, по умолчанию 170 | рост |
| goal_weight | REAL | NOT NULL, по умолчанию 65 | желаемый вес |
| steps_goal | INTEGER | NOT NULL, по умолчанию 8000 | цель по шагам |
| created_at | TEXT | NOT NULL | дата регистрации |

### exercises — справочник упражнений

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| _id | INTEGER | PK, AUTOINCREMENT | идентификатор |
| name | TEXT | NOT NULL, UNIQUE | название |
| category | TEXT | NOT NULL | Кардио, Силовые, Растяжка, Функциональные, Игровые |
| muscle_group | TEXT | NOT NULL | группа мышц |
| kcal_per_min | REAL | NOT NULL | расход при средней нагрузке |
| description | TEXT | | описание |

### workouts — тренировки

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| _id | INTEGER | PK, AUTOINCREMENT | идентификатор |
| user_id | INTEGER | NOT NULL, FK → users, ON DELETE CASCADE | владелец |
| exercise_id | INTEGER | NOT NULL, FK → exercises, ON DELETE RESTRICT | упражнение |
| workout_date | TEXT | NOT NULL | дата `yyyy-MM-dd` |
| start_time | TEXT | NOT NULL | время `HH:mm` |
| duration_min | INTEGER | NOT NULL, CHECK > 0 | длительность |
| intensity | INTEGER | NOT NULL, CHECK 1..5 | интенсивность |
| notes | TEXT | | заметка |

### health_metrics — показатели здоровья

| Поле | Тип | Ограничения | Описание |
|---|---|---|---|
| _id | INTEGER | PK, AUTOINCREMENT | идентификатор |
| user_id | INTEGER | NOT NULL, FK → users, ON DELETE CASCADE | владелец |
| metric_date | TEXT | NOT NULL | дата `yyyy-MM-dd` |
| weight | REAL | NOT NULL | вес, кг |
| pulse | INTEGER | NOT NULL | пульс в покое |
| steps | INTEGER | NOT NULL | шаги за день |
| sleep_hours | REAL | NOT NULL | сон, часы |
| water_ml | INTEGER | NOT NULL | вода, мл |
| | | UNIQUE (user_id, metric_date) | одна запись в день |

Индексы: `idx_workouts_user_date (user_id, workout_date)` и `idx_metrics_user_date (user_id, metric_date)` ускоряют выборку по пользователю и датам.

## Правила целостности

- Удаление пользователя каскадно удаляет его тренировки и показатели.
- Упражнение, которое есть хотя бы в одной тренировке, удалить нельзя (`RESTRICT`). Приложение ловит `SQLiteConstraintException` и показывает сообщение.
- Повторный ввод показателей за ту же дату заменяет запись (`CONFLICT_REPLACE`).
- Название упражнения и логин уникальны.

## Расчёт калорий

Калории в таблице не хранятся, чтобы не дублировать данные: они вычисляются из `kcal_per_min`, длительности и интенсивности.

```
ккал = kcal_per_min × duration_min × (0.6 + 0.2 × intensity)
```

Интенсивность 1…5 даёт коэффициенты 0.8…1.6. В SQL то же выражение собирается методом `CalorieCalculator.sqlExpression()`, в интерфейсе — `CalorieCalculator.calc()`. Формула проверена юнит-тестом.

## Демо-данные

- 3 пользователя: `admin`, `anna`, `ivan`.
- 33 упражнения из массива `seed_exercises` в `strings.xml`.
- 52 тренировки (35 у `anna`, 12 у `ivan`, 5 у `admin`), даты равномерно за последние ~40 дней.
- 44 записи показателей (30 у `anna`, 14 у `ivan`).

## Основные запросы (в Repository)

- Список тренировок: `workouts JOIN exercises`, фильтр по `user_id`, сортировка по дате и времени по убыванию.
- Сводка: `COUNT`, `SUM(duration_min)`, `SUM(<выражение калорий>)` за сегодня и за диапазон `BETWEEN`.
- Список пользователей с числом тренировок: подзапрос `SELECT COUNT(*) FROM workouts WHERE user_id = u._id`.

## Версионирование схемы

`onUpgrade()` пересоздаёт таблицы. Для учебного проекта этого достаточно. В реальном приложении нужны миграции без потери данных (или Room с `Migration`).
