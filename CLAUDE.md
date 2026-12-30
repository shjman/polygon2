# polygon2

Домашнее Android-приложение для учёта личных семейных расходов. Пользователи — двое: автор и жена.
В сторы и куда-либо ещё не публикуется. План: поправить, обновить, добавить немного функциональности и отполировать.

Из этого следует: решения должны быть простыми, без «энтерпрайзного» запаса. В боевой базе настоящие данные,
поэтому любые изменения формата должны читать старые записи.

## Стек

- Kotlin 1.9.0, Jetpack Compose (BOM 2024.04.01), Material 3, Navigation Compose
- Koin 3.2 (DI), корутины и Flow
- Firebase: Auth (вход через Google, FirebaseUI), Firestore, Crashlytics, Performance
- DataStore Preferences (локальные настройки), Timber (логи)
- AGP 8.5.2, Gradle 8.7, compileSdk 34, targetSdk 33, minSdk 26
- Retrofit подключён в `app/build.gradle`, но в коде не используется

Один модуль `:app`, версии зависимостей прописаны прямо в `build.gradle` (version catalog нет).

## Команды

```bash
./gradlew assembleDebug        # сборка (проверено, проходит)
./gradlew installDebug         # тестовое приложение «polygon2 dev», рядом с настоящим
./gradlew installRelease       # настоящее приложение с боевыми данными — только по просьбе пользователя
./gradlew testDebugUnitTest    # сейчас падает, см. «Известные проблемы»
```

В debug-сборке `BuildConfig.testDelayDuration = 2000` — искусственная задержка 2 с перед многими операциями,
чтобы видеть состояния загрузки. В release — 0. Медленный debug не является багом производительности.

## Окружения

| Сборка | applicationId | Firebase-проект | Конфиг |
|---|---|---|---|
| debug | `com.shjman.polygon2.dev` | `spendings-dev` | `app/src/debug/google-services.json` |
| release | `com.shjman.polygon2` | `spendings-2c0d0` | `app/google-services.json` |

Обе сборки подписаны `~/.android/debug.keystore` этого мака (release — тоже, намеренно).
Правила Firestore держать одинаковыми в обоих проектах.

## Структура (`app/src/main/java/com/shjman/polygon2/`)

- `App.kt` — старт Koin и Timber
- `data/` — `Spending`, `Category`, `TrustedUser` и их `*Remote`-варианты для Firestore
- `repository/` — `SpentRepository` (вся работа с Firestore и DataStore), `LogRepository` (Crashlytics)
- `di/module/AppModule.kt` — все зависимости и ViewModel-и
- `ui/EntryPoint.kt` — Scaffold, нижняя навигация, NavGraph; маршруты в `ui/Screens.kt`
- `ui/BaseViewModel.kt` — `launchCatching`: ошибки уходят в snackbar и Crashlytics
- `ui/<экран>/` — Composable + ViewModel

## Договорённости по UI

- Язык интерфейса — английский.
- Итоги показываются в злотых. Выбор валюты планируется позже: для другой валюты хранить курс на день покупки,
  старые записи считать злотыми.

## Экраны

| Экран | Состояние |
|---|---|
| Unauthorized | старт приложения, вход через Google |
| Spent | открывается после входа; ввод расхода (категория, сумма, заметка), клавиатура открывается сама один раз за запуск, при первой клавиатуре — плавающая кнопка в Overview, исчезает вместе с клавиатурой |
| Overview | итог месяца и траты по дням, стрелки по месяцам; тап — редактирование, долгий тап — удаление с подтверждением; кнопка Compare — таблица категории × месяцы |
| Planned | заглушка |
| Setting | выход, категории, шаринг базы |

Категории можно только добавлять (переименования и удаления нет).

## Модель данных

```
entry_point/{uid владельца}              email_owner
    categories/{id}                      id, name
    spendings/{uuid}                     uuid, date, categoryID, spentAmount, note
    trusted_emails/{email}               email
```

- `date` — строка `dd.MM.yyyy HH:mm:ss` (локальное время, без часового пояса). Сортировка и фильтры — на клиенте,
  всегда скачивается вся коллекция.
- `uuid` = строка даты + случайный UUID; это же id документа.
- `spentAmount` — `Int`, только целые. Поле `currency` есть в модели, но не заполняется.
- `category` (имя строкой) — старое поле, у старых записей встречается вместо `categoryID`. Чтение не ломать.
- Экран редактирования ищет расход по `date`, а не по `uuid`.

## Общая база на двоих

Владелец добавляет email второго пользователя в `trusted_emails` и отправляет ссылку
`https://shjman/spendings?dp=<uid владельца>`. Приложение у второго сохраняет путь в DataStore
(`IS_USER_OBSERVE_SOMEBODY`, `DOCUMENT_PATH`) и дальше читает и пишет в базу владельца.
Выход из аккаунта очищает эти настройки.

Доступ ограничивается только правилами Firestore. Копия — `firestore.rules` (снята из Firebase Console
2026-12-30, уже без старого блока `family/`; деплой из репозитория не настроен, при изменении вставлять в консоль вручную).
`entry_point/...` открыт только владельцу и `trusted_emails`; других открытых путей нет.

## Репозиторий

- GitHub `shjman/polygon2` — **публичный** (проверено 2026-12-30), `app/google-services.json` закоммичен.
  Никаких секретов и личных данных в код и коммиты.
- Основная ветка `main`, работа идёт в `develop`.
- `gradlew` и `.idea/` перечислены в `.gitignore`, но уже отслеживаются git.

## Известные проблемы

Найдены при чтении кода, на устройстве не воспроизводились.

- Без сети сохранение расхода крутит спиннер: `set().await()` ждёт ответа сервера.
- Ошибка при сохранении расхода оставляет `isLoading = true` (`SpentViewModel.onSaveButtonClicked`).
  Можно сохранить сумму 0.
- `updateDataAfterSuccessSignIn` при включённом наблюдении пишет в документ владельца; правила это запрещают,
  поэтому наблюдатель при входе должен получать ошибку доступа.
- Ссылка-приглашение, открытая до входа в аккаунт, не срабатывает (`getCurrentUserData()` бросает исключение).
- `ShjmanUnitTest` — это черновик упражнения (анаграммы), падает из-за `android.util.Log`. Настоящих тестов нет.
- UI черновой: надписи вида `amount == `, отладочные заголовки экранов, строки захардкожены на английском.
