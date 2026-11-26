# UROVO DT50 (Android 11): как получить данные встроенного сканера в своём Android-приложении

**Дата исследования:** 2026-11-25
**Область:** UROVO DT50 / DT50S, прошивки Android 11 (проверялись также официальные документы для Android 12/13 — интерфейс настроек сканера у Urovo менялся между поколениями прошивок)
**Вопрос:** приложение пишется «с нуля» (Java/Kotlin), нужно получать штрихкод со встроенного сканера. Нужны точные, проверяемые строки: action, extras, режимы вывода.

### Легенда достоверности

| Метка | Что означает |
|---|---|
| **[Офиц.]** | Официальная документация или официальный код Urovo (en.urovo.com, github.com/urovosamples) |
| **[Платформа]** | Официальная документация Android (developer.android.com) |
| **[Практика]** | Сторонние источники: StackOverflow, инструкции вендоров ПО (Ivanti Glink), код сообщества |
| **[Вывод]** | Моя реконструкция на основе источников; прямого подтверждения нет |
| **[Не подтв.]** | Проверить не удалось; использовать нельзя |

---

## 0.1. ПРОВЕРЕНО НА РЕАЛЬНОМ DT50S (Android 11) — 25.11.2026

Результаты живого теста (adb + скриншоты + uiautomator):

- Устройство: **UROVO DT50S**, Android 11 (SDK 30), сборка `RKQ1.210728.002`, патч 2022-11-05. Сервис сканирования — `com.ubx.uscanner`; настройки — приложение `com.ubx.barcodescanner.tool` (ярлык «Scanner»); рядом стоит `com.ubx.datawedge`.
- **С завода включён Keystroke output** — broadcast ACTION_DECODE_DATA не шлётся, приложение-ресивер молчит. Диагноз ставится через `dumpsys activity broadcasts`: ресивер зарегистрирован (ReceiverList ru.posterminal), но BroadcastRecord по action отсутствует.
- Путь переключения (по экранам): Scanner → меню ⋮ → **Basic Settings** → **Output mode** → строка Output Mode → диалог «Intent output / Keystroke output / Keystroke and Intent output» → **Intent output**.
- На месте подтверждены дефолты: Intent action = `android.intent.ACTION_DECODE_DATA`, Intent string extra = `barcode_string`.
- После переключения broadcast доставлен в приложение: `code=80942726 type=12 len=8` (валидный EAN-8). Пять сканов подряд за 2 с — кнопка удерживалась, подряд одинаковые коды приходят отдельными событиями (нужен дедуп/агрегация в приложении).
- Подписка живёт только пока приложение на экране: Home → `onPause` → ресивер снят, скан теряется. Для фоновой работы — foreground service (в план).
- UI-навигация по настройкам с ПК: `adb shell input tap` + `uiautomator dump` для координат (popup-диалоги в дамп не попадают — координаты строк определялись пиксельным анализом скриншота).

## 0. Короткий ответ

1. **Основной способ — широковещательный Intent без SDK.** Системный сервис сканирования Urovo при успешном декодировании шлёт implicit broadcast с action **`android.intent.ACTION_DECODE_DATA`**; строка штрихкода лежит в extras **`barcode_string`** (String), сырые байты — в **`barcode`** (byte[]), длина — в **`length`** (int), тип символики — в **`barcodeType`** (byte). Всё это подтверждено официальным `constant-values.html` Urovo (см. §3.1) — это не «пример из интернета», а значения констант `ScanManager.ACTION_DECODE`, `ScanManager.BARCODE_STRING_TAG` и др.
2. **SDK не обязателен.** Тот же broadcast приходит и без SDK: достаточно `BroadcastReceiver`, зарегистрированного в коде. SDK (`platform_sdk_v4.1.0326.jar`) нужен только чтобы *переключать* режим вывода и настраивать параметры сканера из приложения.
3. **На устройстве должен быть включён вывод через Intent.** В старом UI это «снять галку `Output by keyboard`» → «output will be done by broadcast»; в новом UI есть явный пункт **`Output mode`: `Intent output` / `Keystroke output` / `Keystroke and Intent output`**.
4. **Ресивер регистрировать в коде, а не в манифесте.** С targetSdk ≥ 26 манифестные ресиверы не получают implicit-broadcast'ы (исключений для `ACTION_DECODE_DATA` нет). Это же объясняет провал в известном отчёте на StackOverflow.
5. **Разрешения не нужны** — в официальном примере манифест вообще не содержит ни одного `<uses-permission>` и ни одного `<receiver>`.

---

## 1. Границы исследования и что именно проверялось

Проверялось три гипотезы:

- **H1:** у Urovo есть официальный Android SDK, и им можно переключать режим вывода сканера.
- **H2:** существует документированный broadcast-контракт (action + extras), работающий без SDK.
- **H3:** существуют «народные» строки вроде `com.urovo.ACTION_SCAN_RESULT`, `SCAN_BROADCAST` — их надо либо подтвердить, либо отбросить.

H1 и H2 подтверждены первичными источниками (официальный API Reference + официальный пример + официальные руководства пользователя). H3 **не подтверждена**: ни один источник не связывает эти строки с Urovo (см. §7).

---

## 2. Официальный SDK Urovo

### 2.1 Что это и где лежит

| Параметр | Значение | Источник |
|---|---|---|
| Название | «UBX SDK API for Android», версия **V4.1.0326** (в шапке HTML — `UBX SDK API for Android V3.1.1`) | [Офиц.] `API Reference_V4.1.0326/`, титул `en.urovo.com/developer/index.html` |
| Формат | **JAR** (не AAR): `platform_sdk_v4.1.0326.jar`, размер **44 910 байт** | [Офиц.] репозиторий, каталог `SDK Release/platform_sdk_v4.1.0326/` |
| Где взять | Официальный GitHub-репозиторий `urovosamples/SDK_ReleaseforAndroid` (каталоги `SDK Release`, `API Reference_V4.1.0326`, `Samples/ScanManager`) | [Офиц.] https://github.com/urovosamples/SDK_ReleaseforAndroid |
| Maven-репозиторий | **Не найден.** Запрос к `search.maven.org` по `urovo` вернул `numFound=1` и единственный артефакт `ng.nownow.urovo:libs-sdk` — это не SDK Urovo | [Офиц. по факту запроса] `https://search.maven.org/solrsearch/select?q=urovo` |
| Лицензия | В корне репозитория **нет файла LICENSE**; условия распространения нигде не опубликованы → проприетарный SDK, условия уточнять у Urovo | [Офиц.] листинг корня репозитория |

Подключение в официальном примере (`Samples/ScanManager/app/build.gradle`):

```gradle
dependencies {
    implementation fileTree(dir: 'libs', include: ['*.jar'])
    implementation files('libs/platform_sdk_v4.1.0326.jar')   // <-- SDK как локальный JAR
}
```

То есть **никаких координат вида `com.urovo:scan:1.0.0` нет** — JAR кладётся в `app/libs`.

### 2.2 Пакеты и классы

Из официального API Reference (`package-summary`):

- `android.device.ScanManager` — доступ к сканеру;
- `android.device.scanner.configuration.PropertyID` — целочисленные ID параметров сканера (`WEDGE_INTENT_ACTION_NAME`, `WEDGE_KEYBOARD_ENABLE`, …);
- `android.device.scanner.configuration.Symbology` / `Constants.Symbology` — типы штрихкодов;
- `android.device.scanner.configuration.Triggering` — режимы триггера (`PULSE`, `CONTINUOUS`, `HOST`);
- `android.device.scanner.configuration.Constants`.

Ключевые методы `ScanManager` (из официального javadoc):

- `boolean openScanner()` / `closeScanner()`;
- `boolean startDecode()` / `stopDecode()`;
- `int getOutputMode()` / `boolean switchOutputMode(int mode)` — **`0` = intent, `1` = text box (по умолчанию 1)**;
- `int[] getParameterInts(int[])` / `int setParameterInts(int[], int[])`;
- `String[] getParameterString(int[])` / `boolean setParameterString(int[], String[])`;
- `lockTrigger()` / `unlockTrigger()`, `enableAllSymbologies(boolean)`.

### 2.3 Важная цитата про режим вывода

`ScanManager.switchOutputMode` (официальный javadoc):

> "Set the output mode of the barcode reader (either send output to text box or as Android intent). TextBox Mode allows the captured data to be sent to the text box in focus. Intent mode allows the captured data to be sent as an implicit Intent. Application interested in the scan data should register an action as ACTION_DECODE broadcast listerner."
>
> "`mode` - 0 if barcode output is to be sent as intent, 1 if barcode output is to be sent to the text box in focus. **The default output mode is TextBox Mode.**"

И в описании шагов использования:

> "6. To begin a decode session, call `startDecode`. **If the configured `PropertyID.WEDGE_KEYBOARD_ENABLE` is 0, your registered broadcast receiver will be called when a successful decode occurs.**"

Это официальное утверждение, что broadcast — не «побочный эффект», а штатный режим, и что на старом UI он включается отключением клавиатурного вывода.

---

## 3. Вариант без SDK: broadcast от системного сервиса

### 3.1 Точные строки — подтверждены первоисточником

Файл `API Reference_V4.1.0326/constant-values.html`, секция `android.device.ScanManager` (дословно):

```
android.device.ScanManager
    public static final java.lang.String ACTION_DECODE            "android.intent.ACTION_DECODE_DATA"
    public static final java.lang.String BARCODE_LENGTH_TAG       "length"
    public static final java.lang.String BARCODE_STRING_TAG       "barcode_string"
    public static final java.lang.String BARCODE_TYPE_TAG         "barcodeType"
    public static final java.lang.String DECODE_DATA_TAG          "barcode"
```

Та же страница в вебе: https://en.urovo.com/developer/android/device/ScanManager.html (секция «Field Summary» / «Constant Field Values»).

Итоговая таблица контракта:

| Что | Значение | Тип extra | Как читать |
|---|---|---|---|
| action | `android.intent.ACTION_DECODE_DATA` | — | `IntentFilter(ACTION)` / `intent.getAction()` |
| текст штрихкода | `barcode_string` | `String` | `intent.getStringExtra("barcode_string")` |
| сырые байты | `barcode` | `byte[]` | `intent.getByteArrayExtra("barcode")` |
| длина данных | `length` | `int` | `intent.getIntExtra("length", 0)` |
| тип символики | `barcodeType` | `byte` | `intent.getByteExtra("barcodeType", (byte)0)` |

Дополнительно, для картинки со сканера (официальный javadoc, п.8):

- запрос: broadcast **`action.scanner_capture_image`**;
- ответ: broadcast **`scanner_capture_image_result`**, extra **`bitmapBytes`** (`byte[]`, JPEG/PNG → `BitmapFactory.decodeByteArray`).

### 3.2 Как это выглядит в официальном примере

`Samples/ScanManager/app/src/main/java/com/scan/demo/ScanManagerDemo.java`:

```java
// :77-83
private static final String ACTION_DECODE        = ScanManager.ACTION_DECODE;   // default action
private static final String ACTION_CAPTURE_IMAGE = "scanner_capture_image_result";
private static final String BARCODE_STRING_TAG   = ScanManager.BARCODE_STRING_TAG;
private static final String BARCODE_TYPE_TAG     = ScanManager.BARCODE_TYPE_TAG;
private static final String BARCODE_LENGTH_TAG   = ScanManager.BARCODE_LENGTH_TAG;
private static final String DECODE_DATA_TAG      = ScanManager.DECODE_DATA_TAG;

// :145-148  (внутри onReceive)
byte[] barcode    = intent.getByteArrayExtra(DECODE_DATA_TAG);
int barcodeLen    = intent.getIntExtra(BARCODE_LENGTH_TAG, 0);
byte temp         = intent.getByteExtra(BARCODE_TYPE_TAG, (byte) 0);
String barcodeStr = intent.getStringExtra(BARCODE_STRING_TAG);
```

И регистрация ресивера — **в коде, с чтением настроенного action из параметров сканера** (`:219-231`):

```java
private void registerReceiver(boolean register) {
    if (register && mScanManager != null) {
        IntentFilter filter = new IntentFilter();
        int[] idbuf = new int[]{PropertyID.WEDGE_INTENT_ACTION_NAME, PropertyID.WEDGE_INTENT_DATA_STRING_TAG};
        String[] value_buf = mScanManager.getParameterString(idbuf);
        if (value_buf != null && value_buf[0] != null && !value_buf[0].equals("")) {
            filter.addAction(value_buf[0]);
        } else {
            filter.addAction(ACTION_DECODE);
        }
        filter.addAction(ACTION_CAPTURE_IMAGE);
        registerReceiver(mReceiver, filter);
    } else if (mScanManager != null) {
        mScanManager.stopDecode();
        unregisterReceiver(mReceiver);
    }
}
```

Вызывается из `onResume()` (`:770`), снимается в `onPause()` (`:763`). Обратите внимание: пример в `onPause()` ещё и вызывает `stopDecode()` — то есть фоновая работа со сканером в примере не предусмотрена (см. §6.4).

**Манифест примера** (`Samples/ScanManager/app/src/main/AndroidManifest.xml`) содержит только `<activity>`: ни одного `<uses-permission>`, ни одного `<receiver>`. [Офиц.]

### 3.3 Значения по умолчанию для action/extra (PropertyID)

`android.device.scanner.configuration.PropertyID` (официальный javadoc, дословно):

> - `WEDGE_INTENT_ACTION_NAME` — "The intent action name is to receive barcode data. **The default is `android.intent.ACTION_DECODE_DATA`**."
> - `WEDGE_INTENT_DATA_STRING_TAG` — "A string tag represents the barcode string. **The default is `barcode_string`**."
> - `WEDGE_INTENT_LABEL_TYPE_TAG` — "A string tag represents the barcode type. **The default is `barcodeType`**."
> - `WEDGE_KEYBOARD_ENABLE` — "This property specifies whether Keyboard mode is enabled. If the configured `PropertyID.WEDGE_KEYBOARD_ENABLE` is 1, append the barcode text to TextBox, input method, or send the barcode text as key events."
> - `WEDGE_KEYBOARD_TYPE` — "0: Auto append text to TextBox. 1: If there is no TextBox, append text to input method. 2: Send key event. 3: Auto append text to input method."

Полезные «соседние» параметры (пригодятся при отладке):

| PropertyID | Смысл | Значения |
|---|---|---|
| `GOOD_READ_BEEP_ENABLE` | бип при **keystroke**-выводе | 0 нет, 1 короткий, 2 резкий |
| `SEND_GOOD_READ_BEEP_ENABLE` | бип при **broadcast**-выводе | — |
| `SEND_GOOD_READ_VIBRATE_ENABLE` | вибро при broadcast-выводе | — |
| `LABEL_APPEND_ENTER` | добавляемый символ при keystroke | 0 нет, 1 CR, 2 IME action done, 3 TAB |
| `LABEL_PREFIX` / `LABEL_SUFFIX` | префикс/суффикс данных | строка |
| `CODING_FORMAT` | кодировка данных штрихкода | — |

Практический вывод: **в broadcast-режиме бип/вибро управляются отдельными параметрами** (`SEND_GOOD_READ_*`), а не `GOOD_READ_*` — частая причина «почему в intent-режиме нет писка». [Офиц. таблица PropertyID]

### 3.4 Минимальный рабочий ресивер (код по документации, на устройстве не прогонялся)

Код ниже — моя сборка по документированному контракту; **[Вывод]**, требует проверки на конкретном ТСД.

```kotlin
private const val ACTION_DECODE = "android.intent.ACTION_DECODE_DATA"

private val scanReceiver = object : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != ACTION_DECODE) return
        val text  = intent.getStringExtra("barcode_string")          // основной путь
        val raw   = intent.getByteArrayExtra("barcode")              // byte[]
        val len   = intent.getIntExtra("length", 0)
        val type  = intent.getByteExtra("barcodeType", 0)            // Symbology id
        val value = text ?: raw?.let { String(it, 0, len, Charsets.UTF_8) } ?: return
        handleScan(value, type)
    }
}

// API 33 и ниже:
registerReceiver(scanReceiver, IntentFilter(ACTION_DECODE))
// targetSdk 34+: ContextCompat.registerReceiver(this, scanReceiver,
//     IntentFilter(ACTION_DECODE), ContextCompat.RECEIVER_EXPORTED)
```

Java-аналог — ровно как в официальном примере (§3.2).

### 3.5 Быстрая проверка на устройстве (рекомендация, не факт)

```bash
adb logcat -s ScanService:* ScanManager:*   # имя тега/процесса зависит от прошивки
adb shell dumpsys activity broadcasts | grep -i ACTION_DECODE_DATA
adb shell pm list packages | grep -i -E "scan|urovo"
```

Если в `dumpsys` видно `android.intent.ACTION_DECODE_DATA` с вашим пакетом в получателях — контракт на этом устройстве живой. **[Вывод]**: имена тегов/пакетов могут отличаться, это лишь способ увидеть факт отправки.

---

## 4. Режимы вывода данных и настройки устройства

### 4.1 Какие режимы реально документированы

| Режим | Есть в документации Urovo? | Как включается |
|---|---|---|
| **Keyboard / Keystroke / Wedge** (эмуляция ввода) | Да | `Output by keyboard` (старый UI) / `Keystroke output`, `Output mode = Keystroke output` |
| **Intent / Broadcast** | Да | `Output by Intent` (старый UI) / `Output mode = Intent output` |
| **Keystroke + Intent одновременно** | Да, на новом UI | `Output mode = Keystroke and Intent output` |
| **Clipboard** | **Не найдено** — в официальных руководствах Urovo режим буфера обмена не описан. [Не подтв.] для DT50 | — |

### 4.2 Старый UI (руководство Urovo Scanner User Guide, 2019, 22 стр.)

Дословно (https://www.scopelink.com.au/wp-content/uploads/2019/12/Urovo-Scanner-User-Guide-20191204.pdf):

> "**Output by keyboard** — Check this mode and the scanning results will be output to the app focus edit box in the foreground by keyboard. **Cancel checking this mode and output will be done by broadcast.**"

> "**Output by Intent** — Cancel checking output by keyboard and output will be done by Intent. … Set broadcasting via a corresponding app to receive tag and motion data of the designated broadcast. **If the scanned data match the app's broadcast tag and motion (tag and motion are editable), the data will be directly received by the BroadcastReceiver.** Any intent transfer value may be separately output or handled in the background."

Там же перечислены типы клавиатурного вывода: `Physical Keyboard`, `Input Method Software`, `Physical Keyboard Only`, `Input Method Only`, а также `Notification Tone`, `Vibrate`, `Operational Key Character` (`None` / `Carriage return` / `Linefeed` / `Tab`).

Раздел называется **`ScanSettings`** и открывается из настроек Android; в руководстве есть рисунок `Figure 1-1 Scan Settings`, но текстового пути в меню не приводится.

### 4.3 Новый UI (руководства устройств на Android 12/13)

CT58 User Guide (Android 12), стр. 43, раздел **Scanner Settings**:

> "**Output mode: Intent output, Keystroke output, Keystroke and Intent output.**"

DT50/DT50S User Guide (ред. 2022), раздел 2.11 **Scan Settings** — там описан только клавиатурный вывод и его подпункты:

> "**2.11.4 Keystroke output.** Check this mode and the scanning results will be output to the app focus edit box in the foreground by keyboard."
> "Keyboard type – options include **Auto text mode**, **Soft keyboard**, **Always physical keyboard** …"
> "Action key character – None、Carriage return、Linefeed、Tab"

**[Вывод]** по расхождению: у Urovo два поколения приложения настроек сканера. В новом (Android 11+) появился единый пункт `Output mode` с тремя значениями и отдельное приложение **ScanWedge** с профилями; в старом — галка `Output by keyboard` и отдельный экран `Output by Intent`. Что именно стоит на конкретном DT50 с Android 11, зависит от сборки прошивки — это надо смотреть на устройстве.

#### Путь в меню — что подтверждено, а что нет

| Утверждение | Достоверность |
|---|---|
| Настройки сканера находятся в системном приложении **Settings** (не в отдельной иконке) | [Офиц.] DT50 Guide 2022: раздел 2.11 «Scan Settings» внутри главы 2 «Device settings»; CT58 Guide: стр. 43 «Scanner Settings» |
| Пункт называется **`Scan settings`** / **`Scanner Settings`** | [Офиц.] там же; Ivanti Glink: «Select **Scanner Settings** from the Android settings» |
| Отдельный экран **`ScanWedge Profiles`** — тоже в Android Settings | [Офиц.] DT50 Guide 2022, разд. 2.12; Ivanti Glink: «You will find ScanWedge Profiles in Android settings» |
| На новых прошивках настройки сканера могут лежать в разделе **`Enterprise feature setting`** | [Практика/Офиц. косвенно] CT58 Guide, стр. 25: «Enterprise featured setting (Scanner settings, Remap Key and so on)» — формулировка допускает такую вложенность, но скриншота нет. **[Вывод]**, требует проверки |
| Точный текст пункта `Output mode` на **DT50 именно с Android 11** | **[Не подтв.]** — скриншота/мануала конкретно этой прошивки не найдено. Подтверждено для CT58 (Android 12) и для старого UI (2019) |

### 4.4 ScanWedge / ScanWedge Profiles (новое поколение)

DT50 User Guide (2022), раздел 2.12:

> "**ScanWedge Profiles** allows to modify the default scan settings and to create new scan settings. 1. Click Default to modify the scan settings for the default application."

В списке приложений устройства:

> "**ScanWedge** — Allows to modify the default settings for scanning and to create new scan settings to be applied to custom software."

CT58 (Android 12), стр. 44:

> "**ScanWedge Profiles** — On this page, you can modify the Settings in the new scan configuration file. Associated apps to this profile."

Сторонняя (но вендорская) инструкция Ivanti Glink по Urovo — самое полезное описание смысла профилей
(https://download.gar.no/doc/android/print/urovo.htm):

> "If you are using multiple apps for barcode scanning on your device, and each app requires different data capture rules, you should use the **ScanWedge Profiles** app to define and assign a unique scanner profile for each app in stead of using the Default Scanner Settings. You will find **ScanWedge Profiles** in Android settings."
>
> "**Intent action** — Glink will listen for an Intent action sent by the Urovo scanner. This parameter must match the value set in the **Scanner settings / ScanWedge** app. If nothing is specified in Glink, Glink will use the default value **`android.intent.ACTION_DECODE_DATA`**."
>
> "**Intent string extra** — This parameter must match the value set in the **Scanner settings / ScanWedge** app. If nothing is specified in Glink, Glink will use the default value **`barcode_string`**."

Это независимое подтверждение дефолтов (action и extra) от интегратора, а не от самой Urovo.

### 4.5 Подводные камни режимов

1. **Двойная обработка.** Если включён `Keystroke and Intent output`, штрихкод и придёт в broadcast, и «напечатается» в сфокусированный `EditText`. Если в приложении есть поле ввода в фокусе — получите и вставленный текст, и событие. Лечение: `Output mode = Intent output` либо убрать фокус с полей. [Офиц. описание режимов + Вывод]
2. **Клавиатурный вывод ≠ мгновенный.** В отчёте на StackOverflow (DT50) разработчик пишет, что данные приходят «letter by letter» и это слишком медленно — типичная причина уходить на Intent. [Практика]
3. **`WEDGE_KEYBOARD_ENABLE` важнее галки в UI.** На старом UI broadcast начинает приходить только когда клавиатурный вывод выключен (цитата в §2.3). Если «broadcast не приходит» — первым делом проверить это.
4. **Action можно переименовать в настройках.** `WEDGE_INTENT_ACTION_NAME` — редактируемый; официальный пример именно поэтому читает action через `getParameterString(...)`, а не хардкодит. Если action на устройстве изменён, а приложение слушает дефолт — тишина. [Офиц. пример, :219-231]
5. **IME/всплывающая клавиатура.** В DT50 Guide (2.13 Feature Settings) есть опции «Input method editor pops up automatically» и «Pop-up input method» — при сканировании в клавиатурном режиме софт-клавиатура может выезжать и мешать. [Офиц.]
6. **`length` и `barcode` vs `barcode_string`.** Для многобайтовых кодировок (кириллица, GS1, бинарные) надёжнее брать `barcode` + `length` и декодировать с явной кодировкой (`CODING_FORMAT` в PropertyID), а не полагаться на `barcode_string`. Официальный пример так и делает: `new String(barcode, 0, barcodeLen)`. [Офиц. + Вывод]

---

## 5. Android 11 и новее: что реально ограничивает

### 5.1 Манифестный ресивер не сработает (targetSdk ≥ 26)

[Платформа] https://developer.android.com/guide/components/broadcast-exceptions:

> "As part of the Android 8.0 (API level 26) background execution limits, apps that target the API level 26 or higher can't register broadcast receivers for implicit broadcasts in their manifest. However, several broadcasts are exempted from these limitations."

`android.intent.ACTION_DECODE_DATA` в списке исключений отсутствует (там системные broadcast'ы: `BOOT_COMPLETED`, `LOCALE_CHANGED`, `ACTION_PACKAGE_*` и т.п.). Значит:

- `<receiver>` с `<intent-filter><action android:name="android.intent.ACTION_DECODE_DATA"/></intent-filter>` в манифесте **не получит** этот broadcast при targetSdk ≥ 26;
- рабочий вариант — **регистрация в коде** (`registerReceiver`) на время жизни экрана/сервиса.

Это же объясняет известный отчёт: StackOverflow 72279124 (Urovo DT50, Xamarin, `targetSdkVersion 30`, ресивер объявлен атрибутом `[BroadcastReceiver(Enabled = true)]`, то есть в манифесте) — «can't get it reach a debugging breakpoint», ответов нет. [Практика] Совпадение с правилом платформы высокое, но прямой причины автор не подтвердил — **[Вывод]**.

### 5.2 Android 11: package visibility

[Платформа] Фильтрация видимости пакетов (https://developer.android.com/training/package-visibility) описывает ограничения на **обнаружение и запуск компонентов других приложений** (`queryIntentActivities`, `resolveActivity`, `bindService`, `startActivity`). Утверждения, что она блокирует доставку broadcast'а в **динамически зарегистрированный** ресивер, в документации нет.

**[Вывод]:** для приёма broadcast от сервиса сканера `<queries>` не требуется; однако если вы будете *явно* запускать/биндить сервис сканера или проверять его наличие через `PackageManager`, `<queries>` с именем пакета сканера понадобится. Имя пакета сервиса сканирования на DT50 инструментально не подтверждено — **[Не подтв.]** (см. §7).

### 5.3 Android 14: обязательный флаг экспорта для runtime-ресиверов

[Платформа] https://developer.android.com/about/versions/14/behavior-changes-14:

> "Apps and services that target Android 14 (API level 34) or higher and use context-registered receivers are required to specify a flag to indicate whether or not the receiver should be exported to all other apps on the device: either `RECEIVER_EXPORTED` or `RECEIVER_NOT_EXPORTED` …"
>
> "**Exception for receivers that receive only system broadcasts** — If your app is registering a receiver only for system broadcasts through `Context#registerReceiver` methods … then it shouldn't specify a flag when registering the receiver."

`ACTION_DECODE_DATA` — **не** системный broadcast (его шлёт вендорское приложение), поэтому при targetSdk 34+ нужен `RECEIVER_EXPORTED`. Ровно это делает рабочая библиотека сообщества (§6.2): `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_EXPORTED)`.

Для Android 11 (API 30) флаг не нужен — обычный `registerReceiver(receiver, filter)`.

### 5.4 Фоновая работа

Официальный пример снимает ресивер и вызывает `stopDecode()` в `onPause()`. Если нужен приём сканов в фоне:

- держать ресивер зарегистрированным дольше (не снимать в `onPause`) и не вызывать `stopDecode()`;
- поднять **foreground service**, иначе процесс быстро становится cached и может быть убит/заморожен;
- помнить, что начиная с Android 14 foreground service требует `foregroundServiceType`.

Прямого указания в документации Urovo, что broadcast доставляется в фоновое приложение, нет — **[Вывод]** на основе общих правил Android.

---

## 6. Известные рабочие примеры

### 6.1 Официальный пример Urovo (эталон)

`https://github.com/urovosamples/SDK_ReleaseforAndroid` → `Samples/ScanManager/`

- `ScanManagerDemo.java` — полный демо-приложение: настройки всех PropertyID, переключение output mode, приём broadcast, захват картинки.
- `build.gradle` — `implementation files('libs/platform_sdk_v4.1.0326.jar')`.
- `AndroidManifest.xml` — без permissions и без receiver'ов.
- В `ScanManagerDemo.java:1588` есть буквальные строки дефолтов:

```java
String[] valueBuffStr = new String[]{"android.intent.ACTION_DECODE_DATA", "barcode_string", "barcodeType"};
```

### 6.2 `react-native-urovo` (сообщество, но код показательный)

`https://github.com/iliapnmrv/react-native-urovo` — обёртка над SDK, используется как решение в принятом ответе на StackOverflow 79361930.

`android/src/main/java/com/urovo/scan/ScannerController.kt`:

```kotlin
if (mode == OUTPUT_MODE_INTENT) {           // OUTPUT_MODE_INTENT = 0
    val filter = IntentFilter(ACTION_DECODE)
    ContextCompat.registerReceiver(reactContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
}
```

`android/src/main/java/com/urovo/scan/broadcast/BroadcastReceiver.kt`:

```kotlin
if (ACTION_DECODE == intent?.action) {
    val barcodeString: String? = intent.getStringExtra(BARCODE_STRING_TAG)
    val type: Int = intent.getByteExtra(BARCODE_TYPE_TAG, 0.toByte()).toInt()
    ...
}
```

Ценность: подтверждает, что связка «`switchOutputMode(0)` → регистрация ресивера на `ACTION_DECODE`» работает в реальном приложении (в т.ч. на Android 13/14-флагах).

### 6.3 StackOverflow — три показательных случая

| Вопрос | Устройство / контекст | Что произошло | Статус |
|---|---|---|---|
| [72279124](https://stackoverflow.com/questions/72279124/) (2022-05-17) | DT50, Xamarin, targetSdk 30 | Ресивер в манифесте не срабатывает; читает `intent.GetStringExtra("key")` | 0 ответов; причина по правилам платформы — манифестный implicit-ресивер (§5.1) |
| [75004472](https://stackoverflow.com/questions/75004472/) (2023-01-04) | DT50, Flutter | «UROVO DT50 Scanner … uses per default the **Keyboard output mode** … Instead you can manually choose the mode **Intent Output** which we prefer», хотят включать из кода | 0 ответов |
| [79361930](https://stackoverflow.com/questions/79361930/) (2025-01-16) | DT40, Android 9, React Native | В настройках стоят `intent action: android.intent.ACTION_DECODE_DATA`, `intent string extra: barcode_string`, но данные `null` | Принят свой ответ: перешли на `react-native-urovo` (SDK) — заработало |

Третий случай важен как «антипример»: разработчик использовал хелпер `DataWedgeIntents.registerBroadcastReceiver({filterActions: [...], filterCategories: ["android.intent.category.DEFAULT"]})`. **[Вывод]:** добавление `category DEFAULT` в `IntentFilter` требует наличия этой категории в самом intent'е; если сервис Urovo шлёт broadcast без категории, такой фильтр не совпадёт. Это правдоподобная причина `null`, но автор её не подтвердил — поэтому это именно гипотеза, а не факт.

### 6.4 Чужие SDK на том же контракте

У Honeywell есть собственный «Barcode Data Intent» с тем же паттерном (action + string extra, работа без библиотеки) — полезно как подтверждение того, что схема «broadcast + extras» типовая для ТСД, но **строки Honeywell к Urovo не относятся**. [Практика] https://sps-support.honeywell.com/s/article/How-to-use-the-Barcode-Data-Intent

---

## 7. Что НЕ подтвердилось (не использовать в коде)

| Строка / утверждение | Результат проверки |
|---|---|
| `com.urovo.ACTION_SCAN_RESULT` | Поиск по точной строке не дал ни одного источника, связывающего её с Urovo. **[Не подтв.]** |
| `SCAN_BROADCAST` (как action Urovo) | То же — совпадений с Urovo нет; это имена из SDK других производителей. **[Не подтв.]** |
| `scan_result` / `SCAN_DATA` как extras Urovo | В официальном API Reference таких констант нет: documented extras — `barcode_string`, `barcode`, `length`, `barcodeType`. **[Не подтв.]** |
| Режим `Clipboard` у сканера Urovo | В официальных руководствах Urovo (2019, DT50 2022, CT58 2023) режим буфера обмена не описан. **[Не подтв.]** |
| `com.urovo.scan.ACTION_START_SCAN`, `com.urovo.scan.service.ScanService`, `com.urovo.device.BIND_SERVICE` | Встречаются в блогах на CSDN (2026) с признаками генеративного контента; ни в официальной документации, ни в официальном примере их нет. **[Не подтв.]**, использовать нельзя |
| Требуются ли `<uses-permission>` для приёма скана | Официальный пример не декларирует ни одного разрешения → **не требуются**. [Офиц.] |
| Есть ли SDK в Maven Central | Не найден (`numFound=1`, артефакт другой компании). [Офиц. по факту запроса] |

---

## 8. Рекомендуемая схема интеграции

**Основной путь (минимум зависимостей):**

1. На ТСД: Settings → `Scan settings` / `Scanner Settings` → `Output mode` = **`Intent output`** (или `Keystroke and Intent output`, если нужен и ввод в поле). На старом UI: снять `Output by keyboard`.
2. Проверить, что `Intent action` = `android.intent.ACTION_DECODE_DATA` и `Intent string extra` = `barcode_string` (или запомнить свои значения).
3. В приложении: `BroadcastReceiver` на этот action, регистрация **в коде**, в `onStart`/`onResume` (или во `Service`/`Application` для фона).
4. Данные брать из `barcode_string`; для не-ASCII — из `barcode` + `length` с явной кодировкой.
5. Проверить на устройстве `adb logcat`/`dumpsys` (§3.5).

**Если нужно управлять сканером из приложения** (включить intent-режим программно, настроить символики, бип):

- подключить `platform_sdk_v4.1.0326.jar` из официального репозитория;
- `new ScanManager()` → `openScanner()` → `switchOutputMode(0)` → регистрация ресивера;
- помнить, что JAR проприетарный и не распространяется через Maven.

**Чего делать не надо:** объявлять ресивер в манифесте (не сработает), хардкодить action без возможности настройки, читать только `barcode_string` без фолбэка на байты.

### Чек-лист приёмки на конкретном DT50 (Android 11)


- [ ] В настройках сканера реально есть `Output mode` (или `Output by keyboard`/`Output by Intent`) — зафиксировать точные названия пунктов и версию прошивки (`Settings → About phone → Build number`).
- [ ] `adb shell dumpsys activity broadcasts | grep ACTION_DECODE_DATA` показывает broadcast при скане.
- [ ] В приложении приходит `barcode_string` и `length` > 0.
- [ ] Поведение при свёрнутом приложении (нужен ли foreground service).
- [ ] Кириллица/GS1 в штрихкоде читается корректно (проверить `CODING_FORMAT`).

---

## 9. Источники

**Официальные Urovo**

1. `android.device.ScanManager` — API Reference: https://en.urovo.com/developer/android/device/ScanManager.html
2. `android.device.scanner.configuration.PropertyID`: https://en.urovo.com/developer/android/device/scanner/configuration/PropertyID.html
3. `android.device` package summary: https://en.urovo.com/developer/android/device/package-summary.html
4. Constant Field Values (точные строки action/extras): `API Reference_V4.1.0326/constant-values.html` в репозитории
5. Официальный репозиторий SDK/примеров: https://github.com/urovosamples/SDK_ReleaseforAndroid
6. Официальный пример: `Samples/ScanManager/app/src/main/java/com/scan/demo/ScanManagerDemo.java`
7. Urovo Scanner User Guide (2019): https://www.scopelink.com.au/wp-content/uploads/2019/12/Urovo-Scanner-User-Guide-20191204.pdf
8. DT50 Mobile Computer User Guide (2022): https://www.bztech.com.br/arquivos/manual-urovo-dt50.pdf
9. DT50S User Guide (Android 13): https://dciscanning.co.za/wp-content/uploads/2024/08/Urovo-DT50S-Enterprise-Smart-Android-13-2D-13MP-Mobile-Computer-User-Guide.pdf
10. CT58 User Guide (Android 12): https://www.mobile4u.es/wp-content/uploads/2023/09/CT58-User-Guide-EN-20231019.pdf

**Android (платформа)**

11. Implicit broadcast exceptions: https://developer.android.com/guide/components/broadcast-exceptions
12. Package visibility filtering: https://developer.android.com/training/package-visibility
13. Android 14 behavior changes (RECEIVER_EXPORTED): https://developer.android.com/about/versions/14/behavior-changes-14

**Сторонние**

14. Ivanti Glink — Urovo scanner options (дефолты action/extra, ScanWedge): https://download.gar.no/doc/android/print/urovo.htm
15. `react-native-urovo` (рабочий пример на SDK): https://github.com/iliapnmrv/react-native-urovo
16. StackOverflow 72279124: https://stackoverflow.com/questions/72279124/
17. StackOverflow 75004472: https://stackoverflow.com/questions/75004472/
18. StackOverflow 79361930: https://stackoverflow.com/questions/79361930/
19. Honeywell Barcode Data Intent (для сравнения паттерна): https://sps-support.honeywell.com/s/article/How-to-use-the-Barcode-Data-Intent
20. Maven Central search API (проверка отсутствия SDK): https://search.maven.org/solrsearch/select?q=urovo
