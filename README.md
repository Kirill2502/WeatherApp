# 🌦 WeatherApp

![Android CI](https://github.com/Kirill2502/WeatherApp/actions/workflows/android.yml/badge.svg) <!-- новое -->

Android-приложение для отображения текущей погоды, прогноза по дням/часам и домашнего виджета, написанное на Kotlin с применением Clean Architecture и MVI.

## ✨ Возможности

- 📍 Определение текущего местоположения через FusedLocationProvider (с поддержкой точной и приблизительной геолокации на Android 12+).
- 🔍 Поиск погоды по названию города.
- 🛡 Валидация поиска: город переключается только после успешного ответа сервера, при ошибке («Город не найден», нет сети) текущие данные остаются на экране. <!-- новое -->
- 🌡 Текущая погода: температура, состояние, иконка, min/max.
- 📅 Прогноз на 3 дня: сегодня и 2 последующих.
- 🕐 Почасовой прогноз: ближайшие 24 часа или выбранный день.
- 💾 Локальное кэширование через Room (работает офлайн).
- 🔄 Кастомный Swipe-to-Refresh для обновления карточки.
- 🌐 Локализация интерфейса и данных (через параметр API lang=ru).
- 🏠 Домашний виджет на Jetpack Glance:
  - Текущая погода, иконка, описание.
  - Фоновое обновление через WorkManager (раз в 30 минут + при смене города).
  - Мгновенное обновление при смене города в приложении.
  - Кэширование иконки с атомарной записью на диск (Coil).

## 🛠 Технологический стек

**Язык и асинхронность**
- Kotlin
- Coroutines + Flow (StateFlow, Channel)
- ViewModel, Lifecycle, repeatOnLifecycle

**Архитектура**
- Clean Architecture (data / domain / presentation)
- MVI (Model-View-Intent) с одноразовыми эффектами
- Repository pattern + Single Source of Truth (SSOT)
- Dependency Inversion для фоновых задач и UI виджета

**Сеть**
- Retrofit 2
- OkHttp 4.12.0 + HttpLoggingInterceptor
- Gson + @SerializedName

**Локальное хранилище**
- Room (SQLite) — погода, прогнозы, почасовка
- DataStore Preferences — выбранный город (нужен виджету в отдельном процессе)
- Composite Primary Keys
- ForeignKey с CASCADE
- @Relation для связывания текущей погоды, дневного и почасового прогноза
- @Transaction для атомарного обновления
- Округление координат до 2 знаков для стабильного ключа кэша (без дублей строк) <!-- новое -->

**Фоновая работа**
- WorkManager 2.9.0 + Hilt Work
- PeriodicWorkRequest (раз в 30 минут) + OneTimeWorkRequest (немедленный триггер)
- Constraints (NetworkType.CONNECTED)
- Умный retry: NetworkError/DataBaseError → retry, ServerError/ParseError → failure

**Виджет**
- Jetpack Glance 1.1.0
- GlanceAppWidget + GlanceAppWidgetReceiver
- AppWidgetProvider metadata (minWidth/minHeight, targetCellWidth/Height, updatePeriodMillis)
- EntryPointAccessors для доступа к Hilt-зависимостям внутри provideGlance
- collectAsState для реактивного обновления UI виджета

**DI**
- Hilt (Dagger Hilt)
- @ActivityRetainedScoped для холдеров
- @HiltWorker + HiltWorkerFactory для WorkManager
- @Binds для инверсии зависимостей (WidgetUiRefresher, WidgetUpdateTrigger, WeatherIconDownloader)

**UI**
- ViewBinding
- Material Design Components
- RecyclerView + ListAdapter
- ViewPager2 + TabLayout
- Picasso (экраны) + Coil (загрузка иконки виджета)

**Тестирование**
- JUnit
- MockK
- kotlinx-coroutines-test
- N Unit-тестов <!-- подставьте число -->

**CI** <!-- новое -->
- GitHub Actions: прогон unit-тестов на каждый push и pull request в main
- Сборка и тесты не требуют API-ключа

## 🧱 Архитектура

Проект разделён на три слоя с чёткими границами:

`presentation → domain ← data`

### 📦 Data
- **remote** — Retrofit API (WeatherApi), обёртка WeatherRemoteDataSource.
- **models (DTO)** — WeatherResponseDTO, LocationDTO, CurrentDTO, ConditionDTO, ForecastDTO, ForecastDayDTO, DayDTO, HourDTO.
- **mappers** — DtoToEntityMapper (DTO → Entity), EntityToDomainMapper (Entity → Domain).
- **room** — CurrentWeatherEntity, ForecastDayEntity, HourlyWeatherEntity, WeatherWithDetails (@Relation), WeatherDao, WeatherDataBase.
- **repository** — WeatherRepositoryImpl.
- **location** — FusedLocationTracker (реализация получения GPS).
- **preferences** — CityPreferencesImpl (DataStore, выбранный город для виджета).
- **worker** — WeatherUpdateWorker (фоновая цепочка обновления), WidgetUpdateScheduler (периодический и немедленный запуск).
- **image** — WeatherIconDownloaderImpl (Coil + атомарная запись иконки в filesDir).

### 📦 Domain
- **models** — CurrentWeather, DailyForecast, HourlyForecast (типизированные данные с Double и LocalDate).
- **repository** — интерфейс WeatherRepository.
- **location** — интерфейс LocationTracker, LocationResult (sealed class) и Coordinates.
- **preferences** — интерфейс CityPreferences.
- **image** — интерфейс WeatherIconDownloader.
- **widget** — интерфейсы WidgetUiRefresher и WidgetUpdateTrigger.
- **useCases** — GetCurrentWeatherUseCase, GetForecastWeatherUseCase, GetHoursForDayUseCase, RefreshWeatherUseCase, TriggerWidgetUpdateUseCase.

### 📦 Presentation
- **fragments** — main, days, hours (каждый со своим ViewModel, UiState, UiEvent).
- **holders** — CityHolder, SelectedDayHolder (@ActivityRetainedScoped для связи между ViewModel).
- **adapters** — RecyclerWeatherAdapter.
- **mappers** — WeatherUiMapper (форматирование Domain → UI).
- **widget** — WeatherWidget (Glance UI), WeatherWidgetReceiver, GlanceWidgetUiRefresher, WidgetEntryPoint.

## 🔄 Поток данных (SSOT)

**Экраны приложения**

`Retrofit → DTO → Entities → Room → Flow → Domain → ViewModel → UI`

**Виджет**

```
ViewModel / WorkManager
        ↓
WeatherUpdateWorker
        ↓
RefreshWeatherUseCase
        ↓
Room
        ↓
WeatherIconDownloaderImpl
        ↓
filesDir/weather_icon.png
        ↓
WidgetUiRefresher
        ↓
Glance → UI виджета
```

Retrofit пишет в Room. Всё остальное читается только из Room.

Это даёт:
- Работу офлайн.
- Единый источник правды.
- Реактивное обновление UI при изменении БД.
- Виджет читает те же данные, что и приложение.

## 🎯 Что реализовано

- ✅ Переход с Volley на Retrofit + OkHttp.
- ✅ Замена LiveData и EventBus на StateFlow и Channel.
- ✅ Переход с MVVM на MVI (одноразовые эффекты через Channel).
- ✅ Кэширование через Room с нормализацией (3 таблицы).
- ✅ SSOT: single source of truth через Room.
- ✅ Hilt для внедрения зависимостей (холдеры на @ActivityRetainedScoped).
- ✅ Абстракция геолокации (LocationTracker + suspendCancellableCoroutine).
- ✅ Вынос бизнес-логики фильтрации часов в Domain (с учетом часовых поясов).
- ✅ Полная локализация (lang=ru, strings.xml, отсутствие Context в ViewModel).
- ✅ Кастомный Swipe-to-Refresh (без ломки верстки).
- ✅ Домашний виджет на Jetpack Glance с реактивным обновлением (collectAsState).
- ✅ Фоновое обновление виджета через WorkManager + Hilt (Periodic + OneTime).
- ✅ Мгновенное обновление виджета при смене города (TriggerWidgetUpdateUseCase).
- ✅ Хранение выбранного города в DataStore (доступно виджету в отдельном процессе).
- ✅ Атомарная запись иконки погоды (File.createTempFile + Os.rename, защита от битых файлов).
- ✅ Инверсия зависимостей для виджета: WidgetUiRefresher (domain) ← GlanceWidgetUiRefresher (presentation), WidgetUpdateTrigger (domain) ← WidgetUpdateScheduler (data).
- ✅ Умный retry в Worker: временные ошибки → retry, логические → failure.
- ✅ Валидация ввода города и безопасное переключение: сначала запрос, потом смена состояния; защита от гонки быстрых вводов (отмена предыдущего запроса). <!-- новое -->
- ✅ Стабильный ключ кэша: координаты округляются до 2 знаков. <!-- новое -->
- ✅ CI на GitHub Actions: unit-тесты на каждый push и pull request. <!-- новое -->
- ✅ N Unit-тестов: ViewModel, Repository, Use Cases и мапперы (MockK + StandardTestDispatcher). <!-- подставьте число -->

## 📸 Скриншоты

<p align="center">
  <img src="screenshots/widget_screen.jpg" width="250"/>
  <img src="screenshots/main_screen.jpg" width="250"/>
  <img src="screenshots/days_screen.jpg" width="250"/>
</p>

## 🚀 Как запустить

1. Клонировать репозиторий

```
git clone https://github.com/Kirill2502/WeatherApp.git
```

2. Получить API-ключ

Зарегистрируйтесь на [weatherapi.com](https://www.weatherapi.com/) и получите бесплатный API-ключ.

3. Настроить local.properties

Создайте файл `local.properties` в корне проекта и добавьте туда ваш ключ:

```
WEATHER_API_KEY=твой_ключ
```

> Без ключа проект соберётся и unit-тесты пройдут (так работает CI), но запросы к API работать не будут. Release-сборка без ключа намеренно не собирается. <!-- новое -->

4. Открыть проект

Откройте проект в Android Studio, дождитесь окончания синхронизации Gradle и запустите приложение на эмуляторе или реальном устройстве (минимальная версия Android — 7.0 / API 24).

5. Запустить тесты

```
./gradlew testDebugUnitTest
```

6. Добавить виджет

Долгое нажатие на рабочем столе → «Виджеты» → WeatherApp → перетащить на экран.

Виджет показывает последний выбранный в приложении город и обновляется при его смене. Если город ещё не выбран, виджет предложит выбрать его в приложении. <!-- изменено -->

## 🔒 Приватность и безопасность <!-- новое -->

- Приложение использует геолокацию только для определения города; название города или координаты (с точностью до ~1 км) отправляются на weatherapi.com для получения погоды.
- API-ключ хранится в `local.properties` и не попадает в репозиторий, но вшивается в собранный APK. Это ограничение клиентских приложений: полностью скрыть ключ можно только через собственный прокси-сервер.
### 5. Добавить виджет

Долгое нажатие на рабочем столе → «Виджеты» → WeatherApp → перетащить на экран.

При первом добавлении виджет сам запросит обновление данных, если город ещё не выбран.
