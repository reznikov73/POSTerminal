# HANDOFF — POSTerminal (передача в новую сессию)

**Дата:** 2026-11-25. **Рабочая папка:** `E:\Work\VSC\POSTerminal`.

## Состояние проекта

- Android-приложение **POSTerminal** для ТСД UROVO: сбор штрихкодов встроенным
  сканером, накопление сессии, выгрузка CSV для 1С.
- Исходники — **Kotlin** (`app/src/main/java/ru/posterminal/`):
  `MainActivity.kt` (журнал), `DocumentActivity.kt` (форма документа), `DocumentDb.kt`
  (SQLite), `DocumentParser.kt`, `DocModels.kt`; `ScanStore.kt` — код v0.3, не используется.
  Версия **0.4** (versionCode 4), APK `out\POSTerminal.apk` (~632 КБ).
- **Проверено на двух устройствах** (пользователь сканировал, broadcast доходит):
  - UROVO DT50S (Android 11, SDK 30, build RKQ1.210728.002, патч 2022-11-05)
  - UROVO DT40 (Android 12, SDK 32, build SQ45T_RU_MYDE_WE__DS__R01_U_240618_01, экран 480×800, плотность 240)
- Сканер: broadcast `android.intent.ACTION_DECODE_DATA`, extras `barcode_string`,
  `barcode` (byte[]), `length`, `barcodeType`. Режим вывода **Intent output**:
  DT50S переключали вручную (приложение Scanner → ⋮ → Basic Settings → Output mode),
  DT40 был уже в Intent (путь там: «Настройки сканера → Режим ввода», UI бывает EN/RU).
  Навигацию по настройкам сканера делали через adb + uiautomator dump + скриншоты.
- Символики (проверено): id **8 = EAN-13**, id **12 = EAN-8**. Полная таблица —
  в `docs/urovo-scan-api.md` (enum Symbology, int-значения не подтверждены).
- Ресивер регистрируется **только в коде** (onResume/onPause); при уходе приложения
  с экрана сканы теряются → для фонового приёма нужен foreground service (в плане).

## Сборка (без Gradle и Android Studio)

`build.ps1` (сейчас цел, версия моя — проверена): aapt2 → kotlinc 2.1.0
(`tools\kotlinc`, работает на JDK 11) → d8 (+kotlin-stdlib.jar) → zipalign → apksigner.
JDK 11: `C:\Program Files\BellSoft\LibericaJDK-11-Full`. SDK:
`C:\Users\Administrator\AppData\Local\Android\Sdk` (build-tools 35.0.0, platform android-34;
в этой сессии `$env:LOCALAPPDATA` и `$env:APPDATA` ПУСТЫЕ — путь задавать явно).
`build.ps1 -Install` — сборка+установка, но вызов adb внутри вложенного PowerShell
иногда роняет исполнитель (exec_process_tree_termination_unconfirmed) — надёжнее
собрать отдельно, потом `adb install -r out\POSTerminal.apk` отдельной командой.
Предупреждения d8 про Kotlin 2.1-метаданные — не ошибки. Файл читается как UTF-8
только с BOM (PS 5.1): после каждой правки перекодировать:
`$t=[IO.File]::ReadAllText($p,[Text.Encoding]::UTF8); [IO.File]::WriteAllText($p,$t,(New-Object Text.UTF8Encoding($true)))`.

Отладка: `adb logcat -s POSTerminal`. Очистка логов: `adb logcat -c` перед тестом.

## GIGA IDE (SDK настроен 25.11.2026 16:17 — ЗАВЕРШЕНО)

- GIGA IDE 2026.1 — форк IntelliJ IDEA Community (`productCode IC`, requires Java 21),
  установлен в `E:\Program Files\GIGA IDE\GIGA IDE 2026.1` (запуск `bin\idea64.exe`).
  Kotlin-плагин есть. Рантайм IDE — JBR 25.0.3.
- Конфигурация проекта: `.idea/modules.xml`, `.idea/POSTerminal.iml`
  (source root `app/src/main/java`, библиотеки `android-34` + `kotlin-stdlib`,
  Kotlin-facet jvmTarget 1.8), `.idea/misc.xml` (output build/ide),
  `.idea/encodings.xml`, `.idea/libraries/android_34.xml` и `kotlin_stdlib.xml`.
  Библиотека android-34 указывает на
  `C:/Users/Administrator/AppData/Local/Android/Sdk/platforms/android-34/android.jar`.
- **SDK проекта: `project-jdk-name="24" project-jdk-type="JavaSDK"`** (JDK 24 из
  `C:\Users\Administrator\AppData\Roaming\GIGAIDE\GIGAIDE-2026.1\options\jdk.table.xml`).
  Проверено по логу: `setLanguageLevelInternal: JDK_24 default: true` — SDK реально
  разворачивается, «<Отсутствует SDK>» больше нет. Прежнее состояние (там стоял
  псевдо-SDK «Kotlin SDK» с `homePath="/"`) — в бэкапе `.idea/misc.xml.bak`.
  В файле остался `languageLevel="JDK_11"`, `.iml` не перезаписывался — на сборку
  это не влияет, APK собирает только `build.ps1` (JDK 11).
- **Лог IDE:** `C:\Users\Administrator\AppData\Local\GIGAIDE\GIGAIDE-2026.1\log\idea.log`
  (в Roaming — только конфиг/options; в Local — system, caches, log).
- **Запуск IDE из шелла агента:** `$env:APPDATA` и `$env:LOCALAPPDATA` пусты, а `$env:PATH`
  содержит устаревшую копию PATH с CRLF. Перед `Start-Process idea64.exe` собирать PATH
  из реестра, иначе Go-плагин снова упадёт на разборе PATH:
  `$env:PATH = (Get-ItemProperty 'HKLM:\SYSTEM\CurrentControlSet\Control\Session Manager\Environment').Path + ';' + (Get-Item 'HKCU:\Environment').GetValue('Path',$null,'DoNotExpandEnvironmentNames')`
- Папки проекта `.gigaide`/`.gigacode` — служебные, не трогать.

## Исправлено 25.11.2026 — «Произошла ошибка IDE»

- Причина: в **пользовательском** PATH (`HKCU\Environment\Path`) стоял символ CR после
  `E:\Program Files\WorkAI\WorkAI\bin`. Go-плагин (0.2.236) разбирает PATH и падал:
  `Illegal char <\n> at index 34: E:\Program Files\WorkAI\WorkAI\bin\n\go.exe` —
  131 `SEVERE` за запуск. К проекту отношения не имела.
- Исправлено: CR/LF удалён (`[Environment]::SetEnvironmentVariable('Path',$v,'User')`),
  тип значения REG_SZ сохранён, все 54 записи на месте, отправлен `WM_SETTINGCHANGE`.
  Бэкап исходной строки: `C:\Users\Administrator\path-hkcu-backup-20261125.txt`.
- Проверено после перезапуска IDE (16:16): `SEVERE`/`ERROR` — **0**, `Illegal char` нет.
  Осталось только безобидное: WARN GigaCode про сеть/JSON (`Failed to fetch inference
  load metrics`, `Unexpected character '<'`) и штатный `InstanceNotOverridableException`.

## v0.4 — документы (сделано 26.11.2026)

- **БД:** `posterminal.db` (SQLite, `DocumentDb`): `documents`, `items`, `barcodes`,
  `scan_log`; FK + каскад, WAL не включён (один поток записи).
- **Экраны:** `MainActivity` — журнал; `DocumentActivity` — форма документа.
  `MainActivity` остался лончером, `DocumentActivity` — `exported=false`.
- **Импорт:** SAF `ACTION_OPEN_DOCUMENT` (кнопка «Файл», можно несколько файлов) и папка
  обмена `Android/data/ru.posterminal/files/inbox` (кнопка «Папка»). Повторный импорт
  того же `uuid` сохраняет введённый факт (по `code`) и признаки работы.
- **Журнал:** поиск (номер/склад/название/наименование/артикул/код/штрихкод — LIKE + EXISTS),
  фильтр статуса и периода, 5 сортировок, долгое нажатие — удаление.
- **Форма:** сканирование по любому штрихкоду строки (+1 к факту), прогресс,
  расхождения, «Начать работу» (`terminalId`, `startedAt`), «Закончить сбор»,
  «Отменить скан» (через `scan_log`).

### Проверено на DT40

- импорт из папки: «Импортировано: 2 из 2»; карточки со статусами и прогрессом;
- сканы `4600000000015` → факт 1 → 2, прогресс «1 из 8 (12%)», строка с расхождением;
- отмена скана, «Начать работу» → «Закончить сбор» → статус «завершён» в журнале;
- фильтры «Готово»/«Новые»/«Все» и поиск по штрихкоду и номеру — отрабатывают;
- SAF-пикер открывается (`documentsui.PickActivity`), выбор файлов вручную не прогоняли.

### Грабли тестирования

- **Не отправлять** синтетический broadcast через adb:
  `am broadcast -a android.intent.ACTION_DECODE_DATA` роняет системный сервис сканера
  `rs.core:remote` (ANR в `UrovoBarcode.onReceive`). Тестировать реальным сканом.
  Внимание: разные строки — правильный action `android.intent.ACTION_DECODE_DATA`,
  а не `android.intent.action.ACTION_DECODE_DATA`.
- `DocumentActivity` не exported → `am start` из shell запрещён (Permission Denial),
  открывать только через журнал.
- Часы DT40 — июнь 2024, поэтому фильтры «Сегодня/7 дней/30 дней» дают пустой список
  при документах от 2026 — не баг фильтра, а сбитые часы (включить автодату).

## Обмен с POSCloud Server (сделано 26.11.2026)

Прямой обмен по сети вместо общих папок: Android-песочница не даёт двум
приложениям видеть файлы друг друга (проверено: чужие файлы в `Download` не видны,
`EACCES` на чтение/изменение/переименование), поэтому POSCloud-клиент на ТСД не нужен.

- **Клиент:** `PosCloudApi.kt` — `/pair`, `/whoami`, `/list`, `/download`, `/upload`,
  `/delete`; TLS с проверкой SHA-256 отпечатка в TrustManager.
- **Настройки:** `PosCloudSettings.kt` (SharedPreferences) + провижининг файлом
  `Android/data/ru.posterminal/files/poscloud.json` (пример — `docs/provisioning-example.json`).
- **Экран:** `SyncActivity.kt` («Обмен» в шапке журнала): подключение по коду,
  проверка связи, приём из `tsd/in`, отправка в `tsd/out`.
- **Выгрузка:** `DocumentWriter.kt` собирает JSON с `qtyFact` и флагами;
  `DocumentDb.state/pendingUpload/markUploaded`.
- В манифесте: `INTERNET`, `usesCleartextTraffic`, активность `SyncActivity`.

### Проверено на живом сервере (193.7.203.222:8090)

- `/pair` по коду подключения → токен устройства `POSTerminal-DT40`;
- `/whoami` → пользователь `rezLinux`; `/list` → 206 файлов;
- файл, положенный в `E:\Cloud\POSCloud\tsd\in\`, доехал до сервера десктоп-клиентом
  и импортирован ТСД («~ ИНВ-000125 (5 строк)»), после импорта удалён с сервера —
  десктоп-клиент убрал его и локально;
- результат `ИНВ-000123` ушёл в `tsd/out/<uuid>.json` и появился в
  `E:\Cloud\POSCloud\tsd\out\` с `qtyFact`, `terminalId=DT40-8d78c1e5`,
  `workStarted=true`.

### Грабли

- **На ТСД не было сети** (Wi-Fi выключен, `Network is unreachable`) — проверяли через
  `adb reverse tcp:18090 tcp:18090` + локальный релей `build/relay.py` на ПК.
  Для реальной работы нужен Wi-Fi/мобильная сеть на терминале.
- `/whoami` отдаёт `{"user","name"}`, а не `userName` — парсить `name`.
- В `HttpURLConnection` нельзя ставить заголовки после `connect()`: отпечаток
  проверяется в `TrustManager`, а не после подключения.
- Часы ТСД по-прежнему 2024 год → `startedAt` в выгрузке неверный.
- Код подключения одноразовый: после успешного `/pair` приложение его стирает.
## Правила совместной работы (важно)

- Пользователь правит код в **GIGA IDE** (там же GigaCode AI). APK собирает ТОЛЬКО
  `build.ps1` — кнопка Build в IDE APK не делает. После правок пользователя —
  пересобрать и переустановить (`adb install -r`).
- Файл на диске = источник истины; перед правками перечитывать (мог править GigaCode).
- Не редактировать один файл одновременно в двух редакторах.

## Запуск и отладка (сделано 25.11.2026)

Готовые конфигурации в `.run/` (тип Shell Script, интерпретатор
`C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe` с
`-NoProfile -ExecutionPolicy Bypass -File`):

| Файл | Команда |
|---|---|
| `Собрать APK.run.xml` | `build.ps1` |
| `Собрать и установить.run.xml` | `build.ps1 -Install` |
| `Установить APK.run.xml` | `scripts\install-apk.ps1` |
| `Запустить приложение.run.xml` | `scripts\run-app.ps1` (`am start -n ru.posterminal/.MainActivity`) |
| `logcat POSTerminal.run.xml` | `scripts\logcat.ps1` (терминал) |
| `Отладка - logcat с очисткой.run.xml` | `scripts\logcat.ps1 -Clear` (терминал) |
| `Инфо об устройстве.run.xml` | `scripts\device-info.ps1` |
| `Собрать debug APK.run.xml` | `build.ps1 -DebugMode` |
| `Отладка - подготовить устройство.run.xml` | `scripts\debug-attach.ps1` |
| `Отладка (JDWP 8700).run.xml` | type="Remote", localhost:8700 |
| `Отладка - отсоединиться.run.xml` | `scripts\debug-detach.ps1` |

- Скрипты в `scripts/`, общий помощник `scripts/adb.ps1`: ищет adb в Android SDK
  (через `[Environment]::GetFolderPath('LocalApplicationData')`, не через
  `$env:LOCALAPPDATA` — он бывает пустым), затем в PATH. Все .ps1 — **UTF-8 с BOM**
  (иначе PS 5.1 ломает кириллицу) + `[Console]::OutputEncoding = UTF8` для консоли IDE.
- Сверено с байткодом плагина `sh-plugin`: `ShConfigurationType`, опции
  `SCRIPT_PATH`, `INDEPENDENT_SCRIPT_PATH`, `SCRIPT_OPTIONS`,
  `SCRIPT_WORKING_DIRECTORY`, `INTERPRETER_PATH`, `INTERPRETER_OPTIONS`,
  `EXECUTE_SCRIPT_FILE`, `EXECUTE_IN_TERMINAL`.
- Проверено: все 7 конфигураций IDE разобрала (`workspace.xml` →
  `<component name="RunManager" selected="Shell Script.Собрать APK">`), ошибок
  загрузки в `idea.log` нет. Команды прогнаны вживую: сборка → 608.4 КБ,
  `adb install -r` → Success, `am start` → старт активити, logcat ловит тег
  `POSTerminal` (проверено `adb shell log -t POSTerminal ...`).
- **Пошаговая отладка (JDWP) — сделана и проверена 25.11.2026.**
  - `build.ps1 -DebugMode` → `aapt2 link --debug-mode` (в APK `application-debuggable`).
  - `scripts\debug-attach.ps1`: `run-as` проверка, `am set-debug-app -w`, `am start`,
    ожидание `pidof`, `adb forward tcp:8700 jdwp:<pid>`. `scripts\debug-detach.ps1` снимает всё.
  - Конфигурации: «Собрать debug APK», «Отладка - подготовить устройство»,
    «Отладка (JDWP 8700)» (type="Remote", localhost:8700, `<module name="POSTerminal"/>`),
    «Отладка - отсоединиться».
  - Библиотека `app-classes` (`.idea/libraries/app_classes.xml` → `build/classes.jar`)
    подключена в модуль: без неё отладчик не найдёт классы и брейкпоинты не встанут.
    `build/` чистится каждой сборкой → APK надо пересобрать перед отладкой.
  - Проверено на DT40: handshake `JDWP-Handshake` на `localhost:8700` возвращает эхо
    (то есть отладчик действительно может подключиться). Сами брейкпоинты в IDE
    программно не проверить — нужен твой запуск Debug.
  - Шаги в README (раздел «Запуск и отладка»).
  - Найдено по пути: PowerShell парсит флаги adb (`-w`, `-r`, `-s`, `--remove`) как
    свои параметры — в скриптах они всегда в кавычках: `Invoke-Adb install '-r' $apk`.
- Известный фон: плагин **Natural Languages** падает с `SEVERE ...
  Spelling.MISPLACED_SPACE in Russian` на русском тексте репозитория (5–10 записей
  за запуск, к работе не относится). Лечится отключением плагина или инспекции Typo.
## Дорожная карта

- [x] v0.1 приём скана (демо), v0.2 накопитель+CSV, v0.3 порт на Kotlin
- [x] v0.4 накладные из 1С, SQLite-хранилище, журнал с поиском и фильтрами,
      форма документа со сканированием (см. раздел ниже)
- [ ] v0.5 выгрузка результата: тот же файл с `qtyFact` и флагами (JSON/XML),
      ручное редактирование количества, `uploadedTo1C`
- [ ] v0.6 ручное количество для весовых (г), поиск по штрихкоду в форме, foreground service
- Ждём от пользователя: тест v0.3 на DT40 (сканы ×2 + «Выгрузить CSV»), формат
  выгрузки номенклатуры из их 1С. 25.11 DT40 подключён по USB (`01892434007451`),
  v0.3 установлена, но **часы сбиты сильнее: `Tue Jun 18 15:36 MSK 2024`** — включить
  автодату, иначе таймштампы в CSV неверные.
- git: репозиторий инициализирован, **коммитов ноль**, всё untracked — откат только
  ручными бэкапами (`.idea/misc.xml.bak` и т.п.).

## Материалы

- `README.md` — сборка, структура, контракт сканера, формат CSV, правила GIGA IDE.
- `docs/urovo-dt50-specs.md` — спецификация DT50/DT50S с источниками.
- `docs/urovo-scan-api.md` — API сканера + раздел «ПРОВЕРЕНО НА РЕАЛЬНОМ DT50S» (§0.1).
- Память workspace: запись об актуальном состоянии (Kotlin, v0.3, toolchain).
