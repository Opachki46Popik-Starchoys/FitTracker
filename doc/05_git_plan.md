# План работы с GitHub

Репозиторий должен выглядеть как проект, который развивался по этапам, а не как одна загрузка архива. Ниже — последовательность коммитов. Используйте свои реальные даты, а коммиты делайте по мере того, как действительно разбираетесь в соответствующей части кода.

## Подготовка

1. Создайте на GitHub пустой публичный репозиторий `fitness-tracker-android` (без README и .gitignore, они уже в проекте).
2. В описании репозитория напишите: «Android-приложение для учёта тренировок и показателей здоровья. Java, SQLite».
3. Добавьте темы (topics): `android`, `java`, `sqlite`, `fitness`.
4. В папке проекта:

```bash
git init
git branch -M main
git remote add origin https://github.com/<ваш-логин>/fitness-tracker-android.git
```

## Рекомендуемые коммиты

| № | Что добавить | Сообщение коммита |
|---|---|---|
| 1 | `.gitignore`, `README.md` (заготовка), Gradle-файлы | `chore: создан проект и настроен Gradle` |
| 2 | `res/values` (цвета, размеры, темы, стили), `values-night`, иконки | `feat: темы, стили и ресурсы (светлая и тёмная тема)` |
| 3 | `model/`, `util/Hasher`, `util/DateFmt`, `util/CalorieCalculator`, тест | `feat: модели данных и утилиты, юнит-тест расчёта калорий` |
| 4 | `db/DbHelper`, `strings.xml` (справочник) | `feat: схема БД SQLite и демо-данные` |
| 5 | `db/Repository` | `feat: Repository с фоновыми запросами` |
| 6 | `LoginActivity`, `SessionManager`, `FitApp`, разметка входа | `feat: регистрация и вход` |
| 7 | `MainActivity`, `HomeFragment`, меню, разметки | `feat: главный экран и нижняя навигация` |
| 8 | `WorkoutsFragment`, `WorkoutAdapter`, `AddWorkoutActivity`, `WorkoutDetailActivity` | `feat: тренировки — список, поиск, фильтр, форма, детали` |
| 9 | `AddMetricActivity`, `HealthFragment`, `HealthHistoryFragment`, `HealthStatsFragment`, `BarChartView` | `feat: показатели здоровья, статистика и диаграммы` |
| 10 | `ProfileFragment` | `feat: профиль, ИМТ, переключатель темы` |
| 11 | `AdminActivity`, `AdminExercisesFragment`, `AdminUsersFragment`, адаптеры | `feat: панель администратора` |
| 12 | `layout-land` | `feat: альбомная ориентация` |
| 13 | `doc/`, `screenshots/`, финальный `README.md` | `docs: документация, тест-кейсы, скриншоты` |

Команды для каждого коммита:

```bash
git add <файлы>
git commit -m "feat: ..."
```

После последнего:

```bash
git push -u origin main
```

Хорошая практика: вести разработку в ветке `develop`, а готовые этапы вливать в `main` через Pull Request. Для этого проекта достаточно 2–3 веток: `main`, `develop`, `feature/admin-panel`.

## Issues и доска задач

Заведите в репозитории несколько Issues и закрывайте их коммитами (`fixes #3`): «Добавить поиск по тренировкам», «Тёмная тема», «Панель администратора», «Исправить сохранение формы при повороте экрана». Можно создать доску Projects с колонками To do, In progress, Done.

## Релиз

После защиты можно собрать APK (Build → Build Bundle(s) / APK(s) → Build APK(s)) и приложить его к релизу `v1.0` на вкладке Releases.

## Чек-лист репозитория перед защитой

- [ ] в корне есть `README.md` со скриншотами, описанием, инструкцией запуска и тестовыми учётными записями
- [ ] есть `.gitignore`, нет папок `build/`, `.gradle/`, `.idea/` и файла `local.properties`
- [ ] проект открывается в Android Studio и собирается без ошибок
- [ ] история коммитов осмысленная, сообщения понятные
- [ ] есть папка `doc/` и `screenshots/`
- [ ] ссылка на репозиторий добавлена в презентацию
