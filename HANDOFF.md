# HANDOFF — POSTerminal

**Дата:** 2026-11-27. **Рабочая папка:** `E:\Work\VSC\POSTerminal`.
**Состояние:** код v0.5 собран и проверен на ТСД; в манифесте всё ещё `versionName 0.4`
(поднять при следующей сборке релиза).

## Что за приложение

Kotlin-приложение для ТСД UROVO: журнал накладных-инвентаризаций из 1С, сканирование
встроенным сканером, обмен результатами с POSCloud Server. Сборка **без Gradle** —
`build.ps1` (aapt2 → kotlinc → d8 → zipalign → apksigner).

Три экрана:

| Класс | Что делает |
|---|---|
| `MainActivity` | журнал документов: поиск, фильтры (статус/период), сортировка, импорт файлов, удаление |
| `DocumentActivity` | форма документа: шапка, прогресс, табличная часть, сканирование, «Начать работу» / «Закончить сбор» |
| `SyncActivity` | обмен с POSCloud Server: подключение по коду, проверка связи, приём из `tsd/in`, отправка в `tsd/out` |

## Тулчейн и сборка

- JDK 11: `C:\Program Files\BellSoft\LibericaJDK-11-Full`.
- Android SDK: `C:\Users\Administrator\AppData\Local\Android\Sdk` (build-tools 35.0.0, platform android-34).
- kotlinc 2.1.0: `tools\kotlinc` (работает на JDK 11).
- В шелле агента `$env:LOCALAPPDATA` и `$env:APPDATA` **пустые** — пути задавать явно.
- `build.ps1` — сборка; `-DebugMode` → APK с `android:debuggable="true"`; `-Install` иногда
  роняет исполнитель, надёжнее собрать и отдельно `adb install -r out\POSTerminal.apk`.
- **PS 5.1 и UTF-8:** все `.ps1` должны быть **с BOM**, иначе кириллица ломается; после
  любой правки перекодировать: `[IO.File]::WriteAllText($p,$t,(New-Object Text.UTF8Encoding($true)))`.
- Версия правится в двух местах: `AndroidManifest.xml` (`versionCode/versionName`) и
  `build.ps1` (`--version-code 4 --version-name "0.4"`).
- `.kt` — UTF-8 без BOM (их читает kotlinc), `build.ps1` — с BOM.

## Проверка на устройстве

- Подключён **DT40** (Android 12, SDK 32), серийник `01892434007451`, USB.
- Логи: `adb logcat -s POSTerminal:V` (журнал/скан), `POSTerminalSync:V` (обмен), `AndroidRuntime:E` (падения).
- Скриншоты: только через `cmd.exe /c "adb exec-out screencap -p > file.png"` — перенаправление
  `>` в PowerShell портит PNG.
- **Часы ТСД сбиты** (2024-06-20) → все таймстампы в документах и `startedAt` неверные.
- **Wi-Fi на ТСД был выключен** — обмен проверяли через туннель (см. ниже). Для реальной
  работы сеть на терминале обязательна.

## Сканер

- Broadcast `android.intent.ACTION_DECODE_DATA`, extras: `barcode_string`, `barcode` (byte[]),
  `length`, `barcodeType`. Ресивер регистрируется **только в коде** (onResume/onPause).
- Проверенные символики: `8 = EAN-13`, `12 = EAN-8`.
- **Не отправлять синтетический broadcast через adb** (`am broadcast -a android.intent.ACTION_DECODE_DATA`):
  это роняет системный сервис сканера `rs.core:remote` (ANR). Сканировать только реальным сканером.
- `DocumentActivity` и `SyncActivity` — `exported=false`, поэтому `am start` из shell запрещён;
  открывать через журнал.

## Данные

- SQLite `posterminal.db`: `documents`, `items`, `barcodes`, `scan_log` (см. `DocumentDb.kt`).
  Статусы: `0` новый, `1` в работе, `2` завершён. `qty_fact IS NULL` = «не считали».
- Формат накладной — `docs/inventory-document.md`; образцы в `data/` (11 документов, JSON + XML,
  имя файла = UUID), генератор `tools/gen-invoices.ps1`.

## Обмен с POSCloud Server (v0.5)

- Файлы: `PosCloudApi.kt` (запросы), `PosCloudSettings.kt` (SharedPreferences + провижининг),
  `SyncActivity.kt` (экран), `DocumentWriter.kt` (JSON результата).
- API сервера: `POST /pair {code, deviceName}` → токен; `GET /whoami` → `{"user","name"}`;
  `GET /list` → `{"files":[{name,size,mtime}]}`; `GET /download?name=`, `POST /upload?name=`
  (тело), `DELETE /delete?name=`. Авторизация — `Authorization: Bearer <токен>`.
- TLS: сертификат проверяется по SHA-256 отпечатку **в TrustManager** (после `connect()`
  заголовки ставить нельзя — на этом уже спотыкались).
- Настройка терминала: экран «Обмен» → вставить `poscloud://connect?...` → «Подключиться по коду».
  Для партии — файл `poscloud.json` в `Android/data/ru.posterminal/files/` (пример:
  `docs/provisioning-example.json`), приложение подхватит при открытии экрана.
- Токен хранится только в настройках приложения; в репозиторий не попадает.
- **Доступы к серверу** (код подключения, токен устройства, логин/пароль Linux-сервера)
  лежат локально в `docs/server-access.local.md` — файл исключён из git правилом `*.local.md`.
  Несекретное: `193.7.203.222:8090`, HTTPS, устройство `POSTerminal-DT40`, отпечаток
  `58005596BA86C6940F77E3C386981EE41D62ACFFAB30084E9843C109376BEA16`.
- **Проверено на живом сервере** `193.7.203.222:8090`: пара по коду, `whoami` → `rezLinux`,
  `list` → 206 файлов, импорт файла из `tsd/in` (десктоп-клиент положил его в `E:\Cloud\POSCloud\tsd\in`),
  выгрузка результата в `tsd/out` — файл доехал до `E:\Cloud\POSCloud\tsd\out`.
- **Проверка без сети на ТСД:** `python build/relay.py` на ПК (слушает 127.0.0.1:18090 →
  сервер) + `adb reverse tcp:18090 tcp:18090`, в настройках приложения host/port = `127.0.0.1:18090`.
  После теста: `adb reverse --remove-all`, релей остановить.

## Git

- `origin` → `https://github.com/reznikov73/POSTerminal.git`,
  `gitverse` → `https://gitverse.ru/reznikov_a/POSTerminal.git`, ветка `main`.
- `.gitignore`: `build/`, `out/`, `tools/kotlinc/`, `tools/*.zip`, `debug.keystore`, `.zwork/`,
  `.gigaide/`, `.gigacode/`, `*.bak`.
- Пушить: `git push origin main` и `git push gitverse main` (upstream — `origin`).

## GIGA IDE (настройка завершена)

- SDK проекта — JDK 24 (`project-jdk-name="24"` в `.idea/misc.xml`, бэкап `misc.xml.bak`).
- Лог IDE: `C:\Users\Administrator\AppData\Local\GIGAIDE\GIGAIDE-2026.1\log\idea.log`
  (в Roaming только конфиг).
- Запуск из шелла агента: `$env:APPDATA`/`LOCALAPPDATA` пусты, а `$env:PATH` несёт устаревший
  CRLF — PATH собирать из реестра, иначе Go-плагин падает.
- Конфигурации запуска — `.run/` (Shell Script + PowerShell): сборка, установка, запуск,
  logcat, инфо об устройстве, отладка.
- JDWP-отладка: `.run/Отладка (JDWP 8700).run.xml` + `scripts/debug-attach.ps1`
  (`am set-debug-app -w`, `adb forward tcp:8700 jdwp:<pid>`); проверено рукопожатием.

## Правила совместной работы

- Пользователь правит код в GIGA IDE (там же GigaCode). **Файл на диске — источник истины**:
  перед правками перечитывать.
- APK собирает **только** `build.ps1`; кнопка Build в IDE APK не делает.
- Не редактировать один файл в двух редакторах одновременно.
- После правок — пересобрать и переустановить, проверить на ТСД.

## Известные шумы (не наши баги)

- Плагин **Natural Languages** в IDE пишет `SEVERE … Spelling.MISPLACED_SPACE in Russian`
  на русском тексте репозитория — на работу не влияет.
- `d8` предупреждает про kotlin-metadata Kotlin 2.1 — безвредно.
- В логах ТСД постоянно светится `mm-camera … SOF Freeze` и `LOWI-Scan` — к приложению не относятся.

## Что дальше (по приоритету)

1. Включить Wi-Fi на ТСД и прогнать обмен без туннеля — это единственная непроверенная часть.
2. Поднять версию до 0.5 (`AndroidManifest.xml` + `build.ps1`), собрать и поставить.
3. Автообмен: при открытии приложения и после «Закончить сбор»; позже — foreground service.
4. Ручной ввод количества в форме документа (критично для весовых «г»: скан даёт +1 грамм).
5. Косметика `SyncActivity`: подписи полей (hint исчезает при заполненном значении), компактнее под 480×800.
6. Удалить `ScanStore.kt` (мёртвый код v0.3) — только по согласованию с пользователем.
7. Перенести/обновить `docs/file-delivery.md`: папочная схема отклонена, актуален только обмен по сети.

## Материалы

- `README.md` — сборка, структура, экраны, формат CSV/документа, обмен, правила IDE.
- `docs/inventory-document.md` — формат накладной (JSON/XML), поля, жизненный цикл флагов.
- `docs/file-delivery.md` — исследование доставки файлов (папочная схема и почему от неё отказались).
- `docs/provisioning-example.json` — пример файла настройки обмена.
- `docs/server-access.local.md` — реальные доступы к серверу (локально, вне git).
- `docs/urovo-scan-api.md`, `docs/urovo-dt50-specs.md` — сканер и железо.
- `data/` — образцы накладных; `tools/gen-invoices.ps1` — генератор.
- `.run/`, `scripts/` — конфигурации запуска и помощники (adb, logcat, отладка).
