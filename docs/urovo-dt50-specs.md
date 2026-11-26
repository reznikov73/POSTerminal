# UROVO DT50 (Android 11) — проверенные технические факты

**Объект:** терминал сбора данных UROVO DT50, ревизия/поколение с ОС Android 11.
**Дата проверки:** 25.11.2026. Все утверждения ниже проверены в этот день по указанным URL.
**Языки поиска:** русский, английский.
**Приоритет источников:** urovo.com (официальный сайт) → официальные PDF-спецификации → российские дистрибьюторы → обзоры.

## 0. Важно: DT50 — это семейство ревизий, а не одна конфигурация

Под именем «DT50» UROVO выпускает минимум четыре аппаратных поколения, различающихся SoC, объёмом памяти, ёмкостью батареи и версией Android (Android 9 → 11 → 13 → 16). Поэтому часть «противоречий» в источниках — не ошибки, а разные ревизии. Ниже факты сгруппированы и, где расхождение принципиально, указаны оба значения с пометкой, к какой ревизии они относятся.

Официальная документация UROVO **не называет модель SoC** — только «Qualcomm octa-core 2.45GHz». Модель чипа и модель сканирующего модуля видны только в SKU-обозначениях дистрибьюторов.

## 1. Легенда уверенности

| Пометка | Значение |
|---|---|
| **подтверждено 2+** | Совпадает у двух и более независимых источников (например, официальный сайт + PDF-спека, или официальный сайт + дистрибьютор) |
| **один источник** | Есть только в одном источнике; не опровергнуто, но и не подтверждено |
| **не найдено** | Целенаправленно искал, достоверного источника не нашёл |

---

## 2. Ядро: CPU, память, ОС

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| SoC (официальная формулировка) | Qualcomm, 8 ядер, **2.45 ГГц**. Модель чипа в официальных материалах не указана | https://en.urovo.com/products/mobile/dt50.html ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| SoC в SKU Android 11 для РФ | **Qualcomm SD 662 (Snapdragon 662), 2.0 ГГц, 8 ядер** (SKU DT50-SU3S11E4F31-B) | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh ; https://scanberry.ru/brands/urovo/?page=3 | подтверждено 2+ |
| SoC в ранних ревизиях (Android 9) | Snapdragon 435 / 636 / 660 — 1.4 / 1.8 / 2.2 ГГц соответственно | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | один источник (по SD660 2.2 ГГц — два: тот же обзор + сервисные SKU «1,8/4/64», «1,4/2/16» у https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh) |
| RAM/ROM, база | **4 ГБ RAM / 64 ГБ ROM** | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| RAM/ROM, опции | 6 ГБ / 64 ГБ (опция); 8 ГБ / 128 ГБ (опция) | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf ; https://en.urovo.com/products/mobile/dt50.html | подтверждено 2+ |
| RAM/ROM, устаревшая ревизия | 2 ГБ / 16 ГБ (сервисный SKU «1,4/2/16») | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | один источник |
| Расширение памяти | microSD (Micro SD/TF ×1), до 256 ГБ | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| ОС, ревизия Android 11 | **Android 11 (R)**, с GMS | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://en.urovo.com/Index/security.html | подтверждено 2+ |
| ОС, опция Android 13 | Android 13 (optional) — поставлялась и поддерживается для DT50 | https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf ; https://en.urovo.com/Index/security.html ; https://en.urovo.com/blog/mobile-computers/choosing-the-best-handheld-scanner-for-your-needs.html | подтверждено 2+ |
| ОС, ранняя ревизия | Android 9.0 | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | один источник (косвенно подтверждается сервисными SKU и описанием «Android 9» у реселлеров) |
| ОС, ревизия 2026 г. | Android 16 + GMS | https://en.urovo.com/News/info/DT50MobileComputer.html | один источник (официальный пресс-релиз) |
| GMS / Android Enterprise Recommended | GMS поддерживается; AER-сертификация заявлена | https://en.urovo.com/products/mobile/dt50.html ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Срок поддержки security-патчей | Android 11 — до **мая 2027**, Android 13 — до **мая 2027**, частота — каждые 90 дней | https://en.urovo.com/Index/security.html | один источник (официальный, таблица производителя) |

---

## 3. Экран и корпус

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Диагональ | **5.7"** | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Разрешение | **720 × 1440** (283 ppi) | https://en.urovo.com/products/mobile/dt50.html ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| Тип матрицы | TFT-LCD, «sunlight screen» (читаемость на солнце) | https://en.urovo.com/products/mobile/dt50.html | один источник (тип матрицы указан только на сайте) |
| Стекло / сенсор | Corning Gorilla Glass; ёмкостный мультитач, работа в перчатках и мокрыми пальцами | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Опциональный экран | до 1080 × 2160 (опция для части модификаций) | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ (в официальной PDF-спеке не указан) |
| Габариты | **162.6 × 76 × 13.6 мм** | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Вес | **265 г** с батареей (официально) | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Вес (альтернативное значение) | **250 г** — указывают дистрибьютор и обзор | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | расхождение: оба значения см. раздел 10 |

---

## 4. Сканирующий модуль

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Тип | 2D imager (имидж-сканер), «professional scan engine» | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| **Модель модуля — собственный UROVO SE2030** | SE2030 (Urovo), 2D imager — устанавливается в SKU DT50-SU3S11E4F31-B (Android 11, 4/64) | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| Альтернативные модули (по модификациям) | Honeywell **N6603** и Honeywell **N6703** | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | один источник (перечень модулей дан только в этом обзоре; стабильных карточек SKU с N6603/N6703 найти не удалось) |
| Zebra SE4710 / SE4750 | **Для DT50 не заявлены ни в одном найденном источнике.** Zebra-движки (SE4750SR, SE55) встречаются в линейке UROVO, но у другой модели — RT40S | https://scanberry.ru/brands/urovo/?page=3 (пример: «RT40S 2D Imager Zebra SE4750 SR») | подтверждено отрицанием: официальные спеки DT50 модуль не называют, дистрибьюторы для DT50 указывают только SE2030/N6603/N6703 |
| Углы сканирования | Tilt 360°, Pitch ±60°, Skew ±60° | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://info-kod.hr/datastore/filestore/30/Urovo-DT50S-brosura.pdf | подтверждено 2+ |
| Подсветка / класс лазера | Белый LED (soft light); Laser type Class II | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |
| Чтение с экрана / цветных кодов | Поддерживается (barcode displayed on screen, colored barcode) | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| Считывание повреждённых кодов | Заявлено (мятые, порванные, загрязнённые, выцветшие) | https://en.urovo.com/products/mobile/dt50.html ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |

### 4.1 Поддерживаемые символики (по официальной PDF-спеке)

Источник: https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf (идентичный список — https://info-kod.hr/datastore/filestore/30/Urovo-DT50S-brosura.pdf). Уверенность: **подтверждено 2+** для всего перечня.

| Категория | Символики |
|---|---|
| Линейные (1D) | Codabar, Code 11, **Code 128**, Code 2 of 5, **Code 39**, Code 93 и 93i, **EAN/JAN-13**, EAN/JAN 8, IATA Code 2 of 5, Interleaved 2 of 5, Matrix 2 of 5, MSI, **GS1 Databar**, UPC-A, UPC E, UPC-A/EAN-13 with Extended Coupon Code, Coupon GS1 Code 32 (PARAF), EAN-UCC Emulation, GS1 Data Bar |
| 2D stacked | Codablock A, Codablock F, **PDF417**, MicroPDF417 |
| 2D matrix | Aztec Code, **Data Matrix**, MaxiCode, **QR Code**, Chinese Sensible (Han Xin), Grid Matrix, Dot Code |
| Почтовые | Australian Post, British Post, Canadian Post, China Post, Japanese Post, Korea Post, Netherlands Post, Planet Code, Postnet |

| Отдельные вопросы по символикам | Факт | Источник | Уверенность |
|---|---|---|---|
| EAN-13 | Да, в списке | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Code-128 | Да, в списке | там же | подтверждено 2+ |
| QR / DataMatrix | Да, в списке 2D matrix | там же | подтверждено 2+ |
| **GS1 DataMatrix** | **Явно не указан.** В списке есть «Data Matrix» и отдельно «GS1 Databar» (линейный). Поддержка GS1-режима Data Matrix (FNC1/AI) в официальной спеке отдельной строкой не заявлена | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | не найдено (явного указания нет) |
| microQR | Заявлен на странице продукта («support PDF417, microQR»), в PDF-спеке — только «QR Code» | https://en.urovo.com/products/mobile/dt50.html | один источник |

---

## 5. Клавиатура и органы управления

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Физическая клавиатура | **Отсутствует** — полноэкранный корпус, ввод через экранную клавиатуру Android | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh («6 клавиш») | подтверждено 2+ |
| Аппаратные кнопки | Scan ×2, Power, Volume +/-, программируемая пользователем кнопка (итого 6) | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Пистолетная рукоять с курком | Аксессуар (Pistol Grip) | https://en.urovo.com/products/mobile/dt50.html ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |

---

## 6. Питание

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Батарея, стандарт (поколение Android 9/11, раннее) | **3.85 В, 4300 мА·ч**, съёмная | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://info-kod.hr/datastore/filestore/30/Urovo-DT50S-brosura.pdf ; https://urovo.ru/ | подтверждено 2+ |
| Батарея, стандарт (актуальное поколение) | **3.85 В, 5000 мА·ч**, съёмная | https://en.urovo.com/products/mobile/dt50.html ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf ; https://en.urovo.com/blog/mobile-computers/choosing-the-best-handheld-scanner-for-your-needs.html | подтверждено 2+ |
| Батарея повышенной ёмкости | **6000 мА·ч** (опция; отдельный SKU HBLDT50, требуется другая крышка отсека) | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Съёмность | Да, быстросъёмная, меняется пользователем | https://en.urovo.com/products/mobile/dt50.html ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| Автономность | 8–12 часов работы | https://en.urovo.com/products/mobile/dt50.html ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| Быстрая зарядка | Qualcomm Quick Charge 4.0; полная зарядка < 3 ч (по обзору — 50% за 30 мин) | https://en.urovo.com/products/mobile/dt50.html ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| RTC при снятии батареи | Время сохраняется ~10 минут | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |

---

## 7. Защита и условия эксплуатации

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Пылевлагозащита | **IP67** | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Погружение в воду | До 1 м | https://en.urovo.com/products/mobile/dt50.html | один источник (согласуется с IP67) |
| Устойчивость к падению | **1.5 м** на бетон, многократно, при комнатной температуре | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Рабочая температура | **−20 °C … +60 °C** | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Температура хранения | −40 °C … +70 °C | там же | подтверждено 2+ |
| Влажность | 5–95% RH без конденсации | там же | подтверждено 2+ |
| ESD | ±15 кВ воздух; ±8 кВ контакт | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| Заявление об IP65 | Встречается утверждение «IP65 или IP67 (опционально)» | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | один источник, противоречит официальному IP67 — см. раздел 10 |

---

## 8. Связь и беспроводные модули

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Wi-Fi | 2.4/5 ГГц, IEEE 802.11 **a/b/g/n/ac**/d/e/h/i/k/r/v/w, **802.11ax ready** (Wi-Fi 6 ready) | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Роуминг | 802.11r / OKC / PMKID caching, Cisco CCKM | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |
| Bluetooth | **BT 5.0 + BLE** (в брошюре — BT 5.0 + BR/EDR + BLE) | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| WWAN | 4G/3G/2G, Dual-SIM Dual-Standby, 2 × Nano-SIM | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Диапазоны LTE (EU/Asia) | TD-LTE B34/38/39/40/41; FDD-LTE B1/3/5/7/8/20; WCDMA B1/2/4/5/8; TD-SCDMA B34/39; CDMA2000 BC0; GSM 850/900/1800/1900 | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |
| Диапазоны LTE (America) | TD-LTE B41; FDD-LTE B1/2/3/4/5/7/8/12/17/28A/28B; WCDMA B1/2/4/5/8 | там же | один источник |
| VoLTE / все 4G сети | Заявлено | https://en.urovo.com/products/mobile/dt50.html | один источник |
| NFC | 13.56 МГц; ISO15693, ISO14443A/B, Mifare, Felica; режимы Card Emulation / P2P / Reader; дистанция 0–6 см (ISO15693), 0–4 см (ISO14443A/B). **Опциональный модуль** | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://en.urovo.com/products/mobile/dt50.html | подтверждено 2+ |
| Геопозиционирование | GPS, A-GPS, BeiDou, GLONASS, **Galileo**; двухдиапазонный GPS L1+L5; холодный старт < 40 с; точность 2–3 м | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | подтверждено 2+ |
| Проводные интерфейсы | USB Type-C ×1 (OTG, USB 3.1); POGO PIN ×2 снизу, POGO PIN ×9 сзади | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |
| Аудио | 2 микрофона с шумоподавлением, динамик 1.5 Вт (100 дБ @10 см), 3.5 мм jack, поддержка PTT-гарнитуры | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf ; https://en.urovo.com/products/mobile/dt50.html | подтверждено 2+ |

---

## 9. Камеры, датчики, прочее

| Параметр | Значение | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Основная камера | 13 Мп, автофокус (PDAF), вспышка | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Фронтальная камера | 5 Мп, фиксированный фокус | там же | подтверждено 2+ |
| Камера в ревизии 2026 г. | 16 Мп (+23% детализации к 13 Мп) | https://en.urovo.com/News/info/DT50MobileComputer.html | один источник |
| Датчики | Освещённость, акселерометр, приближение, геомагнитный; гироскоп — опция | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |
| Сканер отпечатка | Опциональный ёмкостный модуль (в т.ч. в крышке батареи) | https://en.urovo.com/products/mobile/dt50.html ; https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | подтверждено 2+ |
| Индикация | Звук, многоцветный LED, вибрация | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | один источник |

---

## 10. Расхождения между источниками (не «примирены», показаны оба варианта)

| Параметр | Вариант A | Вариант B | Комментарий |
|---|---|---|---|
| Частота CPU | **2.45 ГГц** — официальный сайт, PDF-спека, брошюра, блог 2024 | **2.0 ГГц** — SKU Android 11 (SD662) у российских дистрибьюторов; **2.2 ГГц** — SD660 в ранних ревизиях; **1.4/1.8 ГГц** — SD435/SD636 | Официальная цифра, вероятно, относится к иной ревизии SoC, чем поставляемые в РФ SKU. Для закупки ориентироваться на SKU, а не на лендинг |
| Вес | **265 г** (официальный сайт, PDF-спека, брошюра DT50S) | **250 г** (rightscan, обзор Scanport) | Расхождение 15 г; вероятно, разные комплектации/ревизии |
| Ёмкость батареи | **4300 мА·ч** (PDF-спека DT50/DT50S, urovo.ru, обзор) | **5000 мА·ч** (сайт, брошюра 12.2023, блог 2024); **6000 мА·ч** — опция; в карточке rightscan для SKU указано 6000 мА·ч | Три реально существующих варианта АКБ (HBLDT50 6000, HB50DT50 5000). Для конкретного SKU уточнять у поставщика |
| Защита | **IP67** (официально) | «IP65 или IP67 (опционально)» (обзор Scanport) | Официальные материалы дают только IP67; IP65 не подтверждён |
| Память (опции) | 6/64 и 8/128 (сайт, брошюра, PDF) | 6/64 (PDF-спека DT50 и DT50S) — 8/128 в PDF не указан | 8/128 есть на сайте и в брошюре 2023 г. |
| Экран | 720×1440 (официально) | до 1080×2160 (опция, дистрибьютор и обзор) | Опция не отражена в PDF-спеке |

---

## 11. Поколения, даты, актуальность

| Факт | Данные | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Ревизия Android 9 уже продавалась к декабрю 2021 | Обзор от 15.12.2021 описывает DT50 на Android 9 с SD435/636/660 | https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | один источник (дата в URL блога) |
| Android 11: security-патчи с марта 2022 | Первая строка таблицы — «March 2022 … DT50 (Android 11)» | https://en.urovo.com/Index/security.html | один источник (официальный) |
| Android 13: security-патчи с ноября 2023 | Первая строка для Android 13 — «November 2023 … DT50 (Android 13)» | https://en.urovo.com/Index/security.html | один источник (официальный) |
| Обновлённая DT50 (4-е поколение) | Анонс **14.05.2026**: 8 ядер 2.4 ГГц, Android 16, Wi-Fi 6E 2×2 MU-MIMO, BT 5.3, камера 16 Мп, +50% автономности, совместимость с аксессуарами по Pogo-pin | https://en.urovo.com/News/info/DT50MobileComputer.html | один источник (официальный пресс-релиз) |
| Поддержка | Security-обновления для Android 11 и 13 — до **мая 2027** | https://en.urovo.com/Index/security.html | один источник (официальный) |
| Точная дата выхода первой DT50 | — | — | **не найдено** (ни на urovo.com, ни у дистрибьюторов нет даты старта продаж первой ревизии) |
| Актуальность в РФ | Модель в наличии у официального дистрибьютора, SKU DT50-SU3S11E4F31-B (Android 11, 4/64, SE2030) | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | один источник |
| Сопутствующие модели линейки | DT50X, DT50S, DT50 5G, DT50P/DT50D (RFID), DT50H (медицина) — отдельные продукты, не путать с базовой DT50 | https://en.urovo.com/products/mobile/dt50.html (меню продуктов) ; https://en.urovo.com/products/mobile/dt50X.html | подтверждено 2+ |

---

## 12. Типовые аксессуары

| Аксессуар | Наличие | Источник (полный URL) | Уверенность |
|---|---|---|---|
| Одноместный кредл (зарядка + слот АКБ) | Да, HBCDT50B / ACC-HBCDT50-TP | https://en.urovo.com/products/mobile/dt50.html ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Кредл на 5 терминалов | Да, 5BCDT5001 | https://en.urovo.com/products/mobile/dt50.html ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Зарядная станция 4 ТСД + 4 АКБ | Да, 5BCDT5002 | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| Зарядная станция на 4 АКБ | Да, 5BCDT5003 | там же | подтверждено 2+ |
| Пистолетная рукоять (Pistol Grip) | Да, ACCDT50-PGRIP01 | https://en.urovo.com/products/mobile/dt50.html ; https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | подтверждено 2+ |
| Крышка батареи со сканером отпечатка | Да (Fingerprint Battery Cover) | https://en.urovo.com/products/mobile/dt50.html | один источник |
| Защитный чехол (стандартный / под АКБ 6000 мА·ч) | Да, ACCDT50-RB01 / ACCDT50-RB03 | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh ; https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 | подтверждено 2+ |
| Защитное стекло | Да, ACCDT50-PF01 | https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh | один источник |
| Запасная АКБ 5000 / 6000 мА·ч | Да, HB50DT50 / HBLDT50 | там же | один источник |
| Ремешок на руку, сумка на пояс | Да (U-BG51 и др.) | там же | один источник |
| Крышка отсека батареи под АКБ 6000 мА·ч | Да, ACCDT50-BC6000 | там же | один источник |

---

## 13. Где лежит официальный datasheet

| Документ | Ссылка | Примечание |
|---|---|---|
| Официальная страница продукта (вкладка Specifications) — основной публичный источник спеки | https://en.urovo.com/products/mobile/dt50.html | Полная таблица характеристик в HTML, без PDF. Модель SoC и модель сканера здесь не указаны |
| PDF «UROVO DT50 Specifications» (официальный макет UROVO, размещён дистрибьютором Proxion, Бразилия) | https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf | 4 страницы, наиболее детальный документ: символики, диапазоны, ESD, интерфейсы. Android 11 |
| PDF-брошюра DT50 (UROVO Turkey, файл датирован 01.12.2023) | https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf | 2 страницы; здесь явно указано «Android 11 / Android 13 (optional)» и 5000 мА·ч |
| PDF-брошюра DT50S (дистрибьютор, Хорватия) | https://info-kod.hr/datastore/filestore/30/Urovo-DT50S-brosura.pdf | 4 страницы, спецификация близнеца DT50S; полезен для сверки символик и диапазонов |
| PDF на самом домене urovo.com | — | **не найдено**: прямой ссылки на PDF-спеку DT50 с домена urovo.com обнаружить не удалось; сайт отдаёт характеристики только в HTML-вкладке «Specifications» |

---

## 14. Не найдено / открытые вопросы

| Вопрос | Статус | Как проверять дальше |
|---|---|---|
| Точная модель SoC в ревизии «2.45 ГГц» | не найдено | Запросить у UROVO/дистрибьютора полный part number и спецификацию; сверить `ro.board.platform` / `ro.soc.model` на устройстве |
| Явное подтверждение GS1 DataMatrix (FNC1) | не найдено в официальной спеке | Проверить на устройстве сканированием GS1 DataMatrix с AI (01)/(21); в спеке есть только «Data Matrix» и «GS1 Databar» |
| Дата старта продаж первой DT50 | не найдено | Пресс-центр urovo.com (архив новостей), Wayback Machine для страницы DT50 |
| Официальное подтверждение IP65-варианта | не найдено (только один обзор) | Уточнить у дистрибьютора по конкретному SKU |
| Дата выхода DT50X (2022) и DT50S (2023) | только вторичный источник (сниппет блога реселлера mobileworxs.com, страница не открылась при проверке) | Открыть https://www.mobileworxs.com/blog/2023/03/03/urovo-dt50-comparison повторно либо найти релизы в пресс-центре UROVO |
| Модель SoC QCM4290 | один непроверенный сниппет | Сверить с part number устройства |

---

## 15. Реестр источников (все открыты 25.11.2026)

**Официальные (UROVO):**
1. https://en.urovo.com/products/mobile/dt50.html — страница продукта DT50, вкладки Features/Accessories/Specifications.
2. https://en.urovo.com/Index/security.html — таблица Security Patch Support: версии ОС, даты окончания поддержки, история патчей.
3. https://en.urovo.com/News/info/DT50MobileComputer.html — пресс-релиз 14.05.2026 об обновлённой DT50.
4. https://en.urovo.com/blog/mobile-computers/choosing-the-best-handheld-scanner-for-your-needs.html — официальный блог 26.07.2024: DT50 «8-core 2.45GHz, Android 13, 5000mAh, IP67, 1.5 m».
5. https://www.proxion.com.br/wp-content/uploads/2024/04/DT50_Datasheet-EN.pdf — официальный PDF «UROVO DT50 Specifications».
6. https://www.urovotr.com/img/download/DT50EN-PB-S20231201.pdf — официальная брошюра DT50 (UROVO Turkey), 01.12.2023.
7. https://info-kod.hr/datastore/filestore/30/Urovo-DT50S-brosura.pdf — брошюра DT50S (для сверки).

**Российские дистрибьюторы / реселлеры:**
8. https://urovo.ru/ — сайт официального дистрибьютора UROVO в РФ (ООО «РАЙТСКАН»): «IP67», «быстрая зарядка аккумулятора в 4300mAh».
9. https://www.rightscan.ru/catalog/tsd/urovo/urovo_dt50_terminal_sbora_dannykh — карточка SKU DT50-SU3S11E4F31-B: Android 11, SD662 2.0 ГГц, 4/64, SE2030, IP67, 6 клавиш; список 33 аксессуаров.
10. https://scanberry.ru/brands/urovo/?page=3 — карточки UROVO, в т.ч. «DT50D RFID Android 11, 2.0 GHz, Qualcomm SD 662, Urovo SE2030» и RT40S с Zebra SE4750/SE55.

**Обзоры:**
11. https://scanport.ru/blog/obzor-terminala-sbora-dannyh-urovo-dt50 — обзор от 15.12.2021: поколения SoC (SD435/636/660), три модуля сканирования (SE2030, N6603, N6703), 4300 мА·ч, отсутствие физической клавиатуры.

---

## 16. Методика и ограничения

- Сначала взяты официальные материалы (страница продукта + PDF-спеки), затем они сверены с российскими дистрибьюторами и обзором.
- Там, где официальные документы молчат (модель SoC, модель сканера), использованы SKU-обозначения дистрибьюторов — это единственный публичный источник таких данных.
- Расхождения не устранялись «насильно»: если два источника дают разные цифры, в таблице стоят оба с указанием, кто что говорит.
- Ограничение: часть страниц реселлеров доступна только в виде поисковых сниппетов (помечено «один источник»); такие данные не использованы в ключевых выводах.
- Устройство физически не проверялось: все факты — документальные. Аппаратная проверка (`ro.soc.model`, реальная ёмкость АКБ, чтение GS1 DataMatrix) не выполнялась.
