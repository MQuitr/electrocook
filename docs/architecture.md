# Архитектура Android-клиента

Описание фактической реализации на ревизии `83caeac` (версия 2.1.0). Система клиент-серверная с локальным хранением; в клиенте выделены пакеты presentation, domain и data. Это разделение ответственности, а не заявление о строгой Clean Architecture или MVVM: отдельные ViewModel для экранов не реализованы.

## Общая архитектура

```mermaid
flowchart LR
    subgraph Android["Android — Кулинарный ассистент"]
        UI["Compose / MainActivity / Navigation"]
        Domain["Модели / TodayPlan / ShoppingItems / ReminderTiming"]
        Repo["LocalRecipesRepository"]
        Ops["PackageOperations / PackageInstaller"]
        Pref["SharedPreferences / TodayPlanStore"]
        Net["ServerHealthClient / PackagesApiClient / PackageArchiveClient"]
        DB[("Room / SQLite")]
        FS[("Внутренние файлы изображений")]
        Alarm["AlarmManager / ShoppingReminderReceiver"]
        UI --> Domain
        UI --> Repo
        UI --> Ops
        UI --> Pref
        UI --> Net
        UI --> Alarm
        Repo --> DB
        Ops --> Net
        Ops --> DB
        Ops --> FS
        Ops --> Pref
        DB -. "пути изображений" .-> FS
        Alarm --> Repo
        Alarm --> Pref
        Alarm --> Domain
    end
    Net -->|"HTTP(S) GET: JSON / ZIP"| Server["ElectroCookServer / Ktor"]
    Server --> Catalog[("SQLite: каталог")]
    Server --> Images["Ресурсы фотографий"]
    UI -->|"Внешний Intent"| Stores["Google Play / RuStore / браузер"]
```

Обмен с сервером выполняется только для проверки соединения, получения каталога пакетов и скачивания ZIP. Рецепты читаются из Room; Coil отображает локальные изображения. Списки и состояние Compose обновляются из Flow и наблюдаемого состояния. Избранное и пользовательский план на сервер не отправляются.

## Компоненты проекта

| Пакет/компонент | Назначение |
|---|---|
| MainActivity, presentation/navigation | Вход, Onboarding, темы, маршруты и открытие «Сегодня» из уведомления |
| presentation/screens, components | Экраны и элементы Compose |
| domain/model | Recipe, Ingredient, CookingStep, RecipePackage |
| domain/today | План на дату, объединение покупок, календарная логика напоминаний |
| data/local | Room, DAO, сущности, преобразование в доменные модели |
| data/network | Валидация базового URL, HTTP, health, каталог, архивы |
| data/packages | Скачивание, установка, обновление, удаление и восстановление пакетов |
| data/preferences | Избранное, тема, Onboarding, сервер, план, расписание |
| data/notifications | Планирование AlarmManager и отправка уведомлений |
| ui/theme | Цвета и типографика Material 3 |

## Локальная база Room

Фактические имена столбцов и типы взяты из экспортированной схемы `app/schemas/ru.mquitr.electrocookv2.data.local.ElectroCookDatabase/1.json`. PK — первичный ключ, FK — внешний ключ. В таблицах ингредиентов, шагов и аллергенов ключи составные.

```mermaid
erDiagram
    installed_packages ||--o{ recipes : contains
    recipes ||--o{ recipe_ingredients : includes
    recipes ||--o{ recipe_steps : includes
    recipes ||--o{ recipe_allergens : tagged
    installed_packages {
        TEXT id PK
        TEXT title
        TEXT description
        INTEGER version
    }
    recipes {
        INTEGER id PK
        TEXT packageId FK
        TEXT title
        TEXT description
        INTEGER calories
        REAL proteins
        REAL fats
        REAL carbs
        INTEGER cookingTime
        INTEGER servings
        TEXT imagePath "nullable"
    }
    recipe_ingredients {
        INTEGER recipeId PK, FK
        INTEGER position PK
        TEXT name
        TEXT amount
    }
    recipe_steps {
        INTEGER recipeId PK, FK
        INTEGER stepNumber PK
        TEXT description
        TEXT imagePath "nullable"
    }
    recipe_allergens {
        INTEGER recipeId PK, FK
        TEXT allergen PK
    }
```

Все внешние ключи используют каскадное удаление. recipes.packageId индексирован. На сервере используются другие имена столбцов и отдельный автоинкрементный ключ ингредиента; прямого копирования серверной БД на устройство нет.

## Установка и обновление пакета

```mermaid
sequenceDiagram
    participant UI as Экран пакетов
    participant O as PackageOperations
    participant I as PackageInstaller
    participant S as Ktor
    participant F as Файловая система
    participant D as Room
    UI->>O: install / update
    O->>O: Mutex
    O->>I: Загрузка выбранного пакета
    I->>S: GET /api/packages/{id}/download
    S-->>I: ZIP
    I->>F: Временный архив и распаковка
    I->>I: Проверка путей, манифеста и лимитов
    I->>F: Подготовить каталог новой версии
    I->>D: replacePackageData (транзакция)
    alt Успешная транзакция
        D-->>I: Новая версия активна
        I->>F: Очистка прежней версии и временных файлов
        I-->>UI: Успех
    else Ошибка до завершения транзакции
        D-->>I: Откат изменений
        I->>F: Очистка неактивных файлов
        I-->>UI: Ошибка
    end
```

Это схема основных стадий, включая отказ транзакции; не всякая ошибка файловой очистки означает откат уже завершившейся операции Room. Восстановление PackageOperations.recover сверяет активные версии с Room, удаляет временные и устаревшие файлы, чистит отсутствующие ID избранного и сообщает о недостающих каталогах. Оно не скачивает автоматически потерянные изображения. Стабильные ID рецептов позволяют сохранять избранное при обновлении. При удалении пакета его рецепты и связи удаляются.

Лимиты клиента: ZIP 40 МиБ, до 200 записей в архиве, package.json 4 МиБ, отдельное изображение 8 МиБ, сумма изображений 60 МиБ. Проверяются относительные пути и содержимое манифеста; защищённая замена файлов и транзакция БД уменьшают риск частичной установки. HTTP-редиректы отключены, внешние адреса требуют HTTPS.

## Напоминания о покупках

```mermaid
flowchart TD
    A["Пользователь включил напоминания"] --> B["Планирование AlarmManager"]
    B --> C["BroadcastReceiver: чтение Room и плана"]
    C --> D{"Дата, расписание и разрешение актуальны?"}
    D -->|Нет| Z["Пересчитать расписание или завершить устаревший сигнал"]
    D -->|Да| E{"Есть незакупленные продукты?"}
    E -->|Нет| N["Следующая дата"]
    E -->|Да| F["Проверка разрешения и notify"]
    F --> G{"Вызов успешен?"}
    G -->|Да| H["Записать дату отправки"]
    H --> N
    G -->|"Нет разрешения"| N
    C -->|"Ошибка чтения / тайм-аут"| R{"Остались повторы в текущем дне?"}
    R -->|Да| T["Повтор через 15 минут"]
    T --> C
    R -->|Нет| N
```

Проверка разрешений повторяется непосредственно перед отправкой; SecurityException обрабатывается. Временная ошибка обработки допускает максимум три повторные попытки, если следующая попытка остаётся в текущем календарном дне. При запуске, перезагрузке, смене времени/часового пояса и обновлении приложения расписание пересчитывается. Нажатие на уведомление открывает раздел «Сегодня». Это неточные будильники: время фактической доставки зависит от Android.

## Хранение данных

| Данные | Хранилище |
|---|---|
| Метаданные установленных пакетов, рецепты, ингредиенты, шаги, аллергены | Room |
| Изображения | filesDir/recipe_packages/{id}/versions/v{version}/ |
| Временные архивы | cacheDir |
| Избранное | favorites_preferences |
| План и покупки на локальную дату | today_plan_preferences |
| Настройки сервера | server_preferences |
| Напоминания и календарь отправок | shopping_reminder_preferences |
| Тема | theme_settings |
| Завершение Onboarding | onboarding_preferences |

## Примечания для диплома

Диаграммы являются описанием существующего исходного кода; стрелки обозначают зависимости/потоки данных, а не отдельные сетевые сервисы. Они не показывают несуществующие учётные записи, серверную синхронизацию, оформление заказа или AI-рекомендации. Полная совместимость на разных API и работа при сбоях должны подтверждаться приёмочными тестами, а не только диаграммами.
