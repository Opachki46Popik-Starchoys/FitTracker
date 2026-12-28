# Фитнес-трекер

Android-приложение для учёта тренировок и показателей здоровья. Индивидуальный проект, блок 6 «Здоровье и фитнес».

Пользователь записывает тренировки (упражнение, дата, время, длительность, интенсивность) и видит расчётный расход калорий. Каждый день он вносит вес, пульс, шаги, сон и воду. Приложение показывает историю, средние значения и диаграммы. Администратор ведёт справочник упражнений и управляет пользователями.

## Возможности

| Роль | Что доступно |
|---|---|
| Клиент | регистрация и вход; главный экран со сводкой за сегодня и за 7 дней; список тренировок с поиском и фильтром по категории; добавление, редактирование и удаление тренировки (удаление с отменой); ежедневные показатели здоровья; история и статистика с диаграммами; профиль (рост, целевой вес, цель по шагам, ИМТ); светлая и тёмная тема |
| Администратор | всё перечисленное выше, а также панель администратора: справочник упражнений (добавить, изменить, удалить) и список пользователей (сменить роль, удалить) |

## Технологии

- Java 8, Android Studio, `minSdk 24`, `targetSdk 34`
- SQLite (`SQLiteOpenHelper`), 4 связанные таблицы, внешние ключи
- Паттерн Repository, фоновые операции через `ExecutorService`
- Material Components: BottomNavigationView, TabLayout, TextInputLayout, FAB, Snackbar
- RecyclerView с собственными адаптерами, ViewPager2, Fragment
- Собственный `View` с отрисовкой на Canvas (столбчатая диаграмма)
- SharedPreferences для сессии и темы

## Архитектура

```
ui/        Activity и Fragment: только отображение и обработка ввода
adapter/   адаптеры RecyclerView
db/        DbHelper (схема, демо-данные) и Repository (все SQL-запросы, фоновые потоки)
model/     простые классы данных: User, Exercise, Workout, HealthMetric, HomeSummary
util/      SessionManager, Hasher (SHA-256), DateFmt, CalorieCalculator
view/      BarChartView
```

UI не обращается к базе напрямую: он вызывает `Repository`, тот выполняет запрос в фоновом потоке и возвращает результат в главный поток через `Callback`.

## База данных

```mermaid
erDiagram
    USERS ||--o{ WORKOUTS : "ведёт"
    EXERCISES ||--o{ WORKOUTS : "используется в"
    USERS ||--o{ HEALTH_METRICS : "вносит"
    USERS { int _id PK
            text login UK
            text password_hash
            text full_name
            text role
            int height_cm
            real goal_weight
            int steps_goal
            text created_at }
    EXERCISES { int _id PK
                text name UK
                text category
                text muscle_group
                real kcal_per_min
                text description }
    WORKOUTS { int _id PK
               int user_id FK
               int exercise_id FK
               text workout_date
               text start_time
               int duration_min
               int intensity
               text notes }
    HEALTH_METRICS { int _id PK
                     int user_id FK
                     text metric_date
                     real weight
                     int pulse
                     int steps
                     real sleep_hours
                     int water_ml }
```

Подробное описание таблиц и правил целостности: [doc/02_database.md](doc/02_database.md).

## Запуск

1. Откройте папку проекта в Android Studio (File → Open). Студия сама скачает Gradle и зависимости.
2. Дождитесь окончания Gradle Sync. Если студия предложит обновить версию Android Gradle Plugin, согласитесь.
3. Запустите приложение на эмуляторе или устройстве с Android 7.0 и новее (кнопка Run).
4. Тесты: `./gradlew test` или правый клик по `app/src/test` → Run.

### Тестовые учётные записи

| Логин | Пароль | Роль | Данные |
|---|---|---|---|
| `anna` | `user123` | клиент | 35 тренировок и 30 записей показателей |
| `ivan` | `user123` | клиент | 12 тренировок и 14 записей показателей |
| `admin` | `admin123` | администратор | 5 тренировок |

Справочник при первом запуске содержит 33 упражнения в 5 категориях. Новый пользователь регистрируется на экране входа.

## Документация

- [Требования и сравнение с аналогами](doc/01_requirements.md)
- [База данных](doc/02_database.md)
- [Руководство пользователя и администратора](doc/03_user_guide.md)
- [Тест-кейсы](doc/04_test_plan.md)
- [План коммитов и работа с GitHub](doc/05_git_plan.md)
- [Вопросы к защите](doc/06_defense_qa.md)

## Скриншоты

Папка `screenshots/`


## Автор

Солнцева Ярослава Андреевна, группа 3 инф «В», колледж коммерции, технологий и сервиса КГУ.
