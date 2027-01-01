# Готовность Android-приложения «Лейка» к публикации в RuStore

Дата проверки: 1 января 2027. Проект: Android-репозиторий `LeikaAndroid`. Проверены
release-подпись и APK, live-`assetlinks.json` и passkey на backend, стабильный URL политики,
store-ассеты, установка и вход release-сборки на эмуляторе API 37. Требования сверены с
официальной документацией RuStore: [публикация приложений](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication),
[правила модерации](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/requirement-apps),
[декларация разрешений](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication/new-version-app/declare-app-permissions),
[типы данных](https://www.rustore.ru/help/developers/publishing-and-verifying-apps/app-publication/new-version-app/declare-app-permissions/data-categories).

## Вердикт

**Приложение подготовлено к публикации.** Release-APK подписан постоянным ключом, release-отпечаток
опубликован в `assetlinks.json` и настроен в production-passkey, политика конфиденциальности
доступна по стабильному URL, store-ассеты готовы, подписанный release проверен на эмуляторе.

Осталось на стороне пользователя: заполнить карточку и декларации в RuStore Консоли, загрузить
иконку и скриншоты, отправить версию на модерацию и проверить release на физическом устройстве
(на момент проверки оно не подключено).

## 1. Release-ключ и подпись

- Постоянный ключ: `keystore/leika-release.jks` — PKCS12, RSA 4096, alias `leika`,
  DN `CN=Leika Release, O=Leika, C=RU`, срок действия 10 000 дней.
- `keystore.properties` лежит в корне проекта и указывает на `keystore/leika-release.jks`.
  Оба файла исключены из git (`.gitignore`: `*.jks`, `*.keystore`, `keystore.properties`).
  Пароль хранится только в `keystore.properties` и в документацию/чат не выносится.
  Шаблон без секретов — `keystore.properties.example`.
- **Обязательно сделайте резервную копию** `keystore/leika-release.jks` и `keystore.properties`
  в надёжном месте. Потеря ключа или пароля сделает невозможным выпуск обновлений: RuStore не
  управляет этим ключом.
- `app/build.gradle.kts` подключает release-подпись автоматически, если `keystore.properties`
  существует; без файла release собирается неподписанным. Конфигурация проверена и с постоянным
  ключом, и без него.
- Собранный APK: `app/build/outputs/apk/release/app-release.apk`,
  **14 258 295 байт**, SHA-256 APK
  `24524420CE42D82B520DCD392E073E6CF3C9DC9321CFF14C962A9C5F6D5DF28F`
  (release пересобран после удаления комментариев из кода).
- Сертификат подписи: `CN=Leika Release, O=Leika, C=RU`;
  SHA-256 `44:F4:F5:70:1F:56:01:1A:58:95:49:E6:DA:24:13:23:25:73:63:C3:3D:B8:55:A7:B8:0B:8F:20:AB:11:AE:40`
  (hex `44f4f5701f56011a589549e6da241323257363c33db855a7b80b8f20ab11ae40`).
- `apksigner verify`: схема v2 — **true**, v1/v3 — false. Для `minSdk 26` (Android 8.0) схемы v2
  достаточно. `zipalign -c -P 16 -v 4` — **Verification successful**.
- Debug-APK подписан отладочным сертификатом `70:C0:6B:3C:...:63:D0` (`CN=Android Debug`);
  для RuStore используется только `app-release.apk` из release-сборки.

Проверка:

```powershell
$bt = "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0"
& "$bt\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
& "$bt\zipalign.exe" -c -P 16 -v 4 app\build\outputs\apk\release\app-release.apk
```

## 2. `assetlinks.json` и passkey на backend

- Release-отпечаток добавлен в
  `https://checktheplants.ru/.well-known/assetlinks.json` первым, debug-отпечаток оставлен
  вторым (нужен для debug-сборки).
- Изменения WebPlant закоммичены и отправлены в `origin/Development`: commit `9536627`
  «RuStore: release-отпечаток Android и стабильная политика конфиденциальности». Фронтенд
  задеплоен по FTP (230/230 файлов), live `build-info.json` — version `1.8.4`,
  commit `953662755dff`.
- Production backend: в `Backend/.env` на сервере WebPlant (перед изменением сделан бэкап
  `.env.bak-20270101-133609`) переменная `ANDROID_PASSKEY_CERT_SHA256` заменена на release-отпечаток.
  В production указан только release-отпечаток; debug из backend-переменной убран. Если понадобится
  проверять passkey на debug-сборке, добавьте debug-отпечаток через запятую и повторите env-деплой.
- Выполнен env-only деплой:
  `powershell -File Backend\k8s\scripts\deploy.ps1 -SkipBuild -SkipImageLoad` — `DEPLOY_EXIT=0`.
  Образ backend не пересобирался (код passkey-конфигурации не менялся). Под перезапущен;
  значение проверено в configmap `webplant-env` и в окружении пода. `/health`:
  `status=ok`, `deployTarget=kubernetes`, `backgroundJobs=true`.
- На эмуляторе с release-подписью `pm get-app-links ru.checktheplants.leika` показывает
  `checktheplants.ru: verified` — цифровые ссылки для release-сертификата подтверждены.

Без этого не работали бы вход/создание passkey и открытие ссылок
`https://checktheplants.ru/reset-password...` и `https://checktheplants.ru/garden/<token>`
в release-сборке.

## 3. Стабильный URL политики конфиденциальности

- Опубликован стабильный адрес: **`https://checktheplants.ru/privacy-policy.pdf`**.
  Live-проверка: HTTP 200, `application/pdf`, 112 223 байта;
  SHA-256 `D6BCAF86B04AD4AC40CC062547CEAE00BD4FE88C100DD6744800C6C49B2594F4`
  совпадает с PDF в проекте и в APK.
- Копия политики лежит в `Frontend/public/privacy-policy.pdf` и задеплоена вместе с фронтендом.
  Старый хешированный URL `/assets/PrivacyPolicy-3UaQdfRP.pdf` ещё доступен, но для карточки
  использовать только стабильный `/privacy-policy.pdf`.
- В приложении по-прежнему доступны PDF и текстовые версии документов в «Правовых документах».

## 4. Store-материалы и карточка

- `store/icon-512.png` — 512×512 PNG с полностью непрозрачным фоном `#FAF8F5`.
- `store/screenshots/01-home.png`, `02-my-plants.png`, `03-notifications.png`,
  `04-add-plant.png` — 1080×2248, только интерфейс приложения, без системных панелей.
  Сняты с актуальной debug-сборки; визуально соответствует release-сборке.
- `store/README.md` — черновик названия, краткого и полного описаний, категории, возраста,
  контактов и ссылки на политику (URL обновлён на стабильный).
- В RuStore Консоли уже создана карточка приложения «Лейка» (ID `2063808307`), статус
  «Не опубликовано»; версий нет. Заполнение карточки и деклараций, загрузка иконки/скриншотов
  и отправка на модерацию — на стороне пользователя.

### Чувствительные разрешения

В release-манифесте только одно чувствительное разрешение — `POST_NOTIFICATIONS`. В поле
«Обоснование» можно указать:

> Уведомления о поливе и уходе за растениями. Разрешение необязательное: пользователь может
> отказаться или отключить уведомления в приложении/системе. Данные уведомлений не используются
> для рекламы и не передаются третьим лицам, кроме инфраструктуры доставки.

Остальные разрешения безопасные/транзитивные: `INTERNET`, `ACCESS_NETWORK_STATE`, `VIBRATE`,
`USE_BIOMETRIC`, `USE_FINGERPRINT`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`,
служебное `ru.checktheplants.leika.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`.

### Ориентир для декларации типов данных

Заполняет пользователь; ниже — инвентаризация по коду приложения и политике конфиденциальности:

| Блок RuStore | Что отметить |
| --- | --- |
| Личная информация | `Имя` (имя и username), `Адрес электронной почты`, `ID пользователей`, `Номер телефона` (необязательное поле профиля), `Другие данные` (часовой пояс, настройки уведомлений/согласий, технические данные passkey) |
| Сообщения | `Другие сообщения в приложениях` (текст и фото ИИ-чата) |
| Фото и видео | `Фотографии` (фото растений и вложения чата) |
| Действия в приложении | `Взаимодействие с приложением` (отметки полива/ухода, прочтение и клики уведомлений), `Другой пользовательский контент` (растения, описания, журнал ухода, bio, достижения), `Другие действия` (полив/пропуск/уход) |
| Аналитика сайта в WebView | Встроенный справочник открывает `checktheplants.ru/plants` и `/care` с JavaScript; по политике Яндекс.Метрика/Google Analytics подключаются только после отдельного согласия на аналитические cookie. Если такое согласие может быть дано внутри WebView, учтите `Приблизительное местоположение` (приблизительный регион в GA), `История просмотра веб-страниц`, `ID устройства или другие идентификаторы` |

Не заявляйте как собираемые GPS/точное местоположение, контакты, календарь, SMS/MMS, звонки,
камеру/микрофон, аудио, платёжные данные и покупки, рекламные идентификаторы, отчёты об ошибках
и диагностику: в коде и APK этого нет (нет платёжных/рекламных/краш-аналитических SDK, камера и
галерея не запрашиваются через опасные permission). Решение по категориям аналитики сайта в
WebView примите по фактическому использованию; политика уже описывает её условия.

Итого в Консоли отмечаются **13 пунктов из 38** (счётчик `13 / 38`): 10 основных и 3 категории
аналитики сайта в WebView. Подробная инструкция с готовыми текстами — в
`store/RUSTORE_FILL_GUIDE.md`. Категория приложения: основная **«Образ жизни»**, дополнительную
не выбирать; «Дом и сад» в RuStore нет. Возрастная категория — **6+**. Поисковые теги
(необязательно): Стиль жизни, Личные помощники, Календарь, Блокноты, Энциклопедии.

### Интеграции и push

- Платёжные и рекламные интеграции не подключены. Автоматически найденных в APK интеграций
  Консоль не показала.
- **RuStore Push SDK не интегрирован.** Системные уведомления работают через WorkManager
  (проверка не чаще раза в 15 минут + при входе/возврате/выдаче разрешения). Это не мгновенный
  push, и при force-stop проверка останавливается. Не обещайте мгновенные push-уведомления в
  описании; для публикации это не блокер.

## 5. Проверка release-сборки

- Контрольный прогон после удаления комментариев:
  `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease`
  — `BUILD SUCCESSFUL`; unit-тестов **31**, ошибок/падений — 0; `lintDebug` — ошибок и
  предупреждений нет; release-APK пересобран и подписан тем же ключом.
- Эмулятор `Medium_Phone_API_37.0` (Android API 37): `app-release.apk` установлен поверх
  удалённой debug-версии; package `ru.checktheplants.leika`, `versionCode=1`, `versionName=0.1.0`,
  подпись установленного пакета совпадает с release-сертификатом.
- Вход с временным аккаунтом выполнен; появился системный запрос `POST_NOTIFICATIONS`;
  после разрешения открылся главный экран: «Все растения (1)», тестовое растение загрузилось.
  Фатальных исключений в logcat нет.
- После теста временный аккаунт удалён (повторный вход — HTTP 401), приложение снято с эмулятора,
  эмулятор остановлен. Скриншот главного экрана release сохранён локально как артефакт проверки
  (в репозиторий не входит).
- **На физическом устройстве release не проверялся**: `adb devices` пуст. На реальном устройстве
  остаётся проверить создание/вход по passkey, доставку системных уведомлений, переходы по
  `reset-password` и `garden`-ссылкам, удаление аккаунта через UI. Для установки нужен только
  release-APK; debug-версию с тем же package предварительно удалить.

## Быстрый чек-лист

- [x] Постоянный release-keystore создан, `keystore.properties` заполнен (не в git).
- [x] `assembleRelease` даёт подписанный `app-release.apk`; `apksigner` и `zipalign` успешны.
- [x] SHA-256 release-сертификата добавлен в `assetlinks.json` и `ANDROID_PASSKEY_CERT_SHA256`.
- [x] Опубликован стабильный URL политики `https://checktheplants.ru/privacy-policy.pdf`.
- [x] Подготовлены store-иконка, 4 скриншота и черновик карточки.
- [x] Release проверен на эмуляторе: установка, вход, уведомления, verified app links.
- [ ] Заполнить карточку, контакты, категорию, возраст и декларации в RuStore Консоли.
- [ ] Загрузить `store/icon-512.png` и скриншоты из `store/screenshots/`.
- [ ] Проверить release на физическом устройстве (passkey, ссылки, уведомления, удаление аккаунта).
- [ ] Сделать резервную копию `keystore/leika-release.jks` и `keystore.properties`.
