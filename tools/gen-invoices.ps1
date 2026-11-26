# Генератор образцов накладных «Инвентаризация» (JSON + XML) для POSTerminal.
# Детерминированный: один и тот же seed -> одни и те же данные.
#
# Запуск:  powershell -ExecutionPolicy Bypass -File .\tools\gen-invoices.ps1
# Результат: <uuid>.json и <uuid>.xml в папке data.

$ErrorActionPreference = 'Stop'

$root = Join-Path (Get-Location).Path 'data'
if (-not (Test-Path $root)) { New-Item -Path $root -ItemType Directory -Force | Out-Null }
$rand = New-Object System.Random(20261126)

$goods = @(
    @{ n = 'Гвоздь строительный 3,0×70 мм';                  a = 'GV-3070'; u = 'шт'; q = 1200;  b = 2 }
    @{ n = 'Гвоздь строительный 4,3×50 мм';                  a = 'GV-4350'; u = 'шт'; q = 800;   b = 1 }
    @{ n = 'Саморез по дереву 3,5×35 мм';                    a = 'SR-3535'; u = 'шт'; q = 5000;  b = 1 }
    @{ n = 'Шуруп универсальный 4×40 мм (весовой)';          a = 'SH-4040'; u = 'г';  q = 15000; b = 1 }
    @{ n = 'Дюбель-гвоздь 6×40 мм';                          a = 'DG-0640'; u = 'шт'; q = 2000;  b = 1 }
    @{ n = 'Анкер клиновой 8×80 мм';                         a = 'AN-0808'; u = 'шт'; q = 240;   b = 3 }
    @{ n = 'Гайка М8 оцинкованная';                          a = 'NT-M8';   u = 'шт'; q = 3000;  b = 1 }
    @{ n = 'Шайба М8';                                       a = 'WS-M8';   u = 'шт'; q = 4000;  b = 1 }
    @{ n = 'Болт М10×60';                                    a = 'BT-1060'; u = 'шт'; q = 600;   b = 1 }
    @{ n = 'Труба ПП 25×3,5 мм, 2 м';                        a = 'PP-2520'; u = 'шт'; q = 120;   b = 1 }
    @{ n = 'Уголок ПП 25 мм 90°';                            a = 'PP-2590'; u = 'шт'; q = 340;   b = 1 }
    @{ n = 'Муфта ПП 25 мм';                                 a = 'PP-25M';  u = 'шт'; q = 260;   b = 1 }
    @{ n = 'Кран шаровой 1/2 дюйма';                         a = 'KR-1220'; u = 'шт'; q = 75;    b = 2 }
    @{ n = 'Смеситель для мойки';                            a = 'MX-0012'; u = 'шт'; q = 18;    b = 1 }
    @{ n = 'Сифон гибкий 1 1/4 дюйма';                       a = 'SF-114';  u = 'шт'; q = 46;    b = 1 }
    @{ n = 'Лента ФУМ 12 мм';                                a = 'FM-0012'; u = 'шт'; q = 220;   b = 1 }
    @{ n = 'Пакля сантехническая 100 г';                     a = 'PK-0100'; u = 'г';  q = 5000;  b = 1 }
    @{ n = 'Кабель ВВГнг 3×1,5 (бухта 100 м)';               a = 'KV-3150'; u = 'шт'; q = 12;    b = 1 }
    @{ n = 'Розетка накладная 16 А';                         a = 'RS-0016'; u = 'шт'; q = 140;   b = 2 }
    @{ n = 'Выключатель одноклавишный';                      a = 'VK-0001'; u = 'шт'; q = 160;   b = 1 }
    @{ n = 'Автомат защиты C16';                             a = 'AV-C16';  u = 'шт'; q = 90;    b = 1 }
    @{ n = 'Щиток распределительный 12 модулей';             a = 'SCH-12';  u = 'шт'; q = 26;    b = 1 }
    @{ n = 'Лампа светодиодная E27 10 Вт';                   a = 'LM-0007'; u = 'шт'; q = 300;   b = 2 }
    @{ n = 'Прожектор LED 50 Вт';                            a = 'PJ-0050'; u = 'шт'; q = 34;    b = 1 }
    @{ n = 'Кабель-канал 20×10 мм, 2 м';                     a = 'KK-2010'; u = 'шт'; q = 85;    b = 1 }
    @{ n = 'Грунтовка глубокого проникновения 10 л';         a = 'GR-2500'; u = 'шт'; q = 42;    b = 1 }
    @{ n = 'Эмаль ПФ-115 белая 1,9 кг';                      a = 'PF-115W'; u = 'шт'; q = 60;    b = 2 }
    @{ n = 'Краска водоэмульсионная 15 л';                   a = 'KR-1515'; u = 'шт'; q = 22;    b = 1 }
    @{ n = 'Растворитель 646, 1 л';                          a = 'RS-0646'; u = 'шт'; q = 48;    b = 1 }
    @{ n = 'Кельма штукатурная 250 мм';                      a = 'KL-0250'; u = 'шт'; q = 30;    b = 1 }
    @{ n = 'Шпаклёвка финишная 25 кг';                       a = 'SP-2500'; u = 'шт'; q = 36;    b = 1 }
    @{ n = 'Кисть флейцевая 50 мм';                          a = 'KS-0050'; u = 'шт'; q = 120;   b = 1 }
    @{ n = 'Валик меховой 250 мм';                           a = 'VL-0250'; u = 'шт'; q = 90;    b = 1 }
    @{ n = 'Круг отрезной 125×1,2 мм';                       a = 'KR-0012'; u = 'шт'; q = 150;   b = 2 }
    @{ n = 'Диск шлифовальный 125 мм, Р80';                  a = 'DS-0125'; u = 'шт'; q = 180;   b = 1 }
    @{ n = 'Сверло по металлу 6 мм';                         a = 'SV-0006'; u = 'шт'; q = 210;   b = 1 }
    @{ n = 'Бита PH2 50 мм (уп. 10 шт)';                     a = 'BT-PH2';  u = 'шт'; q = 130;   b = 1 }
    @{ n = 'Рулетка 5 м';                                    a = 'RL-0005'; u = 'шт'; q = 55;    b = 1 }
    @{ n = 'Уровень строительный 60 см';                     a = 'UR-0060'; u = 'шт'; q = 24;    b = 1 }
    @{ n = 'Перчатки х/б с ПВХ (пара)';                      a = 'PR-0001'; u = 'шт'; q = 400;   b = 1 }
    @{ n = 'Мешки для мусора 120 л (уп. 10)';                a = 'MS-0120'; u = 'шт'; q = 260;   b = 1 }
    @{ n = 'Плитка керамическая «Белая» 200×200 мм';         a = 'PL-0001'; u = 'шт'; q = 96;    b = 1 }
    @{ n = 'Клей плиточный 25 кг';                           a = 'KL-0025'; u = 'шт'; q = 30;    b = 1 }
    @{ n = 'Скотч упаковочный 48 мм×66 м';                   a = 'SK-4866'; u = 'шт'; q = 340;   b = 1 }
    @{ n = 'Стяжка нейлоновая 200 мм (уп. 100)';             a = 'ST-0200'; u = 'шт'; q = 150;   b = 1 }
)

$rowCounts = 3, 5, 6, 8, 11, 14, 17, 20, 24, 30
$warehouses = @(
    @{ c = 'СК-01'; n = 'Основной склад' }
    @{ c = 'СК-02'; n = 'Склад инструмента' }
    @{ c = 'СК-03'; n = 'Склад стройматериалов' }
    @{ c = 'ТЗ-01'; n = 'Торговый зал' }
    @{ c = 'СК-05'; n = 'Склад сантехники' }
)
$titles = @(
    'Инвентаризация товаров на складе'
    'Инвентаризация ТМЦ'
    'Инвентаризация остатков'
    'Пересчёт остатков на складе'
)

function New-Ean13([int]$seq) {
    $base = '460' + $seq.ToString('D9')
    $sum = 0
    for ($i = 0; $i -lt 12; $i++) {
        $d = [int]::Parse($base[$i])
        if ($i % 2 -eq 0) { $sum += $d } else { $sum += $d * 3 }
    }
    $chk = (10 - ($sum % 10)) % 10
    return ($base + $chk)
}

$barcodeSeq = 100
$created = @()

for ($d = 0; $d -lt $rowCounts.Count; $d++) {
    $rows = $rowCounts[$d]
    $id = [guid]::NewGuid().ToString()

    # выбор товаров без повторов
    $picked = New-Object System.Collections.ArrayList
    $used = New-Object 'System.Collections.Generic.HashSet[int]'
    while ($picked.Count -lt $rows) {
        $idx = $rand.Next(0, $goods.Count)
        if ($used.Add($idx)) { [void]$picked.Add($goods[$idx]) }
    }

    $lines = New-Object System.Collections.ArrayList
    for ($i = 0; $i -lt $picked.Count; $i++) {
        $g = $picked[$i]
        $line = $i + 1

        # количество по учёту: база * коэффициент 0.5..2.0, округление до целого
        $factor = 0.5 + $rand.NextDouble() * 1.5
        $qty = [int][math]::Max(1, [math]::Round($g.q * $factor))

        # штрихкоды: базовое количество + иногда ещё один
        $barcodes = New-Object System.Collections.ArrayList
        $bcCount = [int]$g.b
        if ($rand.NextDouble() -lt 0.25) { $bcCount++ }
        for ($b = 0; $b -lt $bcCount; $b++) {
            [void]$barcodes.Add((New-Ean13 $barcodeSeq))
            $barcodeSeq++
        }

        [void]$lines.Add([pscustomobject]@{
            line     = $line
            code     = ('{0:D6}' -f (120 + $line * 4 + $d))
            name     = $g.n
            article  = $g.a
            unit     = $g.u
            qty      = $qty
            barcodes = $barcodes
        })
    }

    $wh = $warehouses[$d % $warehouses.Count]
    $doc = [pscustomobject]@{
        id     = $id
        number = ('ИНВ-{0:D6}' -f (124 + $d))
        date   = (Get-Date '2026-11-26').AddDays(-$d).ToString('yyyy-MM-dd')
        title  = $titles[$d % $titles.Count]
        whCode = $wh.c
        whName = $wh.n
    }

    # ---------- JSON ----------
    $j = New-Object System.Text.StringBuilder
    [void]$j.Append("{`r`n")
    [void]$j.Append("  `"schema`": `"posterminal.inventory/1`",`r`n")
    [void]$j.Append("  `"id`": `"$($doc.id)`",`r`n")
    [void]$j.Append("  `"number`": `"$($doc.number)`",`r`n")
    [void]$j.Append("  `"date`": `"$($doc.date)`",`r`n")
    [void]$j.Append("  `"title`": `"$($doc.title)`",`r`n")
    [void]$j.Append("  `"warehouse`": {`r`n")
    [void]$j.Append("    `"code`": `"$($doc.whCode)`",`r`n")
    [void]$j.Append("    `"name`": `"$($doc.whName)`"`r`n")
    [void]$j.Append("  },`r`n")
    [void]$j.Append("  `"terminalId`": null,`r`n")
    [void]$j.Append("  `"workStarted`": false,`r`n")
    [void]$j.Append("  `"startedAt`": null,`r`n")
    [void]$j.Append("  `"collectionFinished`": false,`r`n")
    [void]$j.Append("  `"uploadedTo1C`": false,`r`n")
    [void]$j.Append("  `"items`": [`r`n")
    for ($k = 0; $k -lt $lines.Count; $k++) {
        $l = $lines[$k]
        [void]$j.Append("    {`r`n")
        [void]$j.Append("      `"line`": $($l.line),`r`n")
        [void]$j.Append("      `"code`": `"$($l.code)`",`r`n")
        [void]$j.Append("      `"name`": `"$($l.name)`",`r`n")
        [void]$j.Append("      `"article`": `"$($l.article)`",`r`n")
        [void]$j.Append("      `"unit`": `"$($l.unit)`",`r`n")
        [void]$j.Append("      `"qtyAccount`": $($l.qty),`r`n")
        [void]$j.Append("      `"qtyFact`": null,`r`n")
        [void]$j.Append("      `"barcodes`": [`r`n")
        for ($b = 0; $b -lt $l.barcodes.Count; $b++) {
            $tail = ''
            if ($b -lt $l.barcodes.Count - 1) { $tail = ',' }
            [void]$j.Append("        `"$($l.barcodes[$b])`"$tail`r`n")
        }
        [void]$j.Append("      ]`r`n")
        $tailItem = ''
        if ($k -lt $lines.Count - 1) { $tailItem = ',' }
        [void]$j.Append("    }$tailItem`r`n")
    }
    [void]$j.Append("  ]`r`n")
    [void]$j.Append("}`r`n")
    [IO.File]::WriteAllText((Join-Path $root "$id.json"), $j.ToString(), (New-Object Text.UTF8Encoding($false)))

    # ---------- XML ----------
    $x = New-Object System.Text.StringBuilder
    [void]$x.Append("<?xml version=`"1.0`" encoding=`"UTF-8`"?>`r`n")
    [void]$x.Append("<inventory xmlns=`"urn:posterminal:inventory:1`" schema=`"posterminal.inventory/1`" id=`"$($doc.id)`">`r`n")
    [void]$x.Append("  <number>$($doc.number)</number>`r`n")
    [void]$x.Append("  <date>$($doc.date)</date>`r`n")
    [void]$x.Append("  <title>$($doc.title)</title>`r`n")
    [void]$x.Append("  <warehouse code=`"$($doc.whCode)`">$($doc.whName)</warehouse>`r`n")
    [void]$x.Append("  <terminalId/>`r`n")
    [void]$x.Append("  <workStarted>false</workStarted>`r`n")
    [void]$x.Append("  <startedAt/>`r`n")
    [void]$x.Append("  <collectionFinished>false</collectionFinished>`r`n")
    [void]$x.Append("  <uploadedTo1C>false</uploadedTo1C>`r`n")
    [void]$x.Append("  <items>`r`n")
    foreach ($l in $lines) {
        [void]$x.Append("    <item>`r`n")
        [void]$x.Append("      <line>$($l.line)</line>`r`n")
        [void]$x.Append("      <code>$($l.code)</code>`r`n")
        [void]$x.Append("      <name>$($l.name)</name>`r`n")
        [void]$x.Append("      <article>$($l.article)</article>`r`n")
        [void]$x.Append("      <unit>$($l.unit)</unit>`r`n")
        [void]$x.Append("      <qtyAccount>$($l.qty)</qtyAccount>`r`n")
        [void]$x.Append("      <qtyFact/>`r`n")
        [void]$x.Append("      <barcodes>`r`n")
        foreach ($bc in $l.barcodes) { [void]$x.Append("        <barcode>$bc</barcode>`r`n") }
        [void]$x.Append("      </barcodes>`r`n")
        [void]$x.Append("    </item>`r`n")
    }
    [void]$x.Append("  </items>`r`n")
    [void]$x.Append("</inventory>`r`n")
    [IO.File]::WriteAllText((Join-Path $root "$id.xml"), $x.ToString(), (New-Object Text.UTF8Encoding($false)))

    $created += [pscustomobject]@{
        Файл       = "$id.json"
        Номер      = $doc.number
        Дата       = $doc.date
        Склад      = "$($doc.whCode) $($doc.whName)"
        Строк      = $lines.Count
        КолУчёту   = ($lines | Measure-Object -Property qty -Sum).Sum
        Штрихкодов = ($lines | ForEach-Object { $_.barcodes.Count } | Measure-Object -Sum).Sum
    }
}

$created | Format-Table -AutoSize | Out-String -Width 200
