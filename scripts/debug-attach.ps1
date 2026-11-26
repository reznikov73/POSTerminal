# Подготовка JDWP-отладки: устройство ждёт отладчик, порт 8700 проброшен.
# После этого в IDE запускается конфигурация «Отладка (JDWP 8700)».
#
# Требования:
#   - APK собран с -DebugMode (android:debuggable="true"), иначе Art не откроет JDWP;
#   - подключено ровно одно устройство.
#
# Конфигурация запуска: .run\Отладка - подготовить устройство.run.xml

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

$port = 8700
$pkg = 'ru.posterminal'
$component = 'ru.posterminal/.MainActivity'

$devices = @(Invoke-Adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice\s*$' })
if ($devices.Count -eq 0) { throw "Нет подключённых устройств (adb devices пуст)." }
if ($devices.Count -gt 1) { throw "Подключено больше одного устройства — оставьте одно." }

# 1. Проверим, что установлена debug-сборка: run-as работает только у debuggable APK.
Invoke-Adb shell run-as $pkg true | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "ВНИМАНИЕ: установленная сборка не debuggable — JDWP не подключится." -ForegroundColor Yellow
    Write-Host "Соберите: powershell -File .\\build.ps1 -DebugMode, затем установите APK." -ForegroundColor Yellow
}

# 2. Приложение должно ждать отладчик на старте.
Invoke-Adb shell am set-debug-app '-w' $pkg
Invoke-Adb shell am force-stop $pkg
Invoke-Adb shell am start -n $component | Out-Null

# 3. PID появляется не сразу — ждём.
$pidApp = ''
for ($i = 0; $i -lt 20; $i++) {
    $pidApp = ((Invoke-Adb shell pidof $pkg) -join '').Trim()
    if ($pidApp) { break }
    Start-Sleep -Milliseconds 300
}
if (-not $pidApp) { throw "Не удалось получить PID приложения $pkg." }

# 4. Проброс порта на JDWP-транспорт процесса.
$existing = (Invoke-Adb forward '--list') -join "`n"
if ($existing -match "tcp:$port") { Invoke-Adb forward '--remove' "tcp:$port" | Out-Null }
Invoke-Adb forward "tcp:$port" "jdwp:$pidApp" | Out-Null
if ($LASTEXITCODE -ne 0) { throw "adb forward завершился с ошибкой $LASTEXITCODE" }

Write-Host ""
Write-Host "Готово: $pkg (pid $pidApp) ждёт отладчик на localhost:$port" -ForegroundColor Green
Write-Host "Теперь запустите в GIGA IDE конфигурацию «Отладка (JDWP 8700)» кнопкой Debug (Shift+F9)." -ForegroundColor Green
Write-Host "Пробный брейкпоинт: MainActivity.kt:91 (onScanIntent)." -ForegroundColor DarkGray
