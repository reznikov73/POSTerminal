# Поток логов приложения в консоль (аналог отладки без брейкпоинтов).
#   scripts\logcat.ps1          — только логи POSTerminal и падения (AndroidRuntime)
#   scripts\logcat.ps1 -Clear   — сначала очистить буфер, потом поток
# Конфигурации запуска: .run\logcat POSTerminal.run.xml, .run\Отладка - logcat с очисткой.run.xml

param([switch]$Clear)

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

if ($Clear) {
    Invoke-Adb logcat '-c'
    if ($LASTEXITCODE -ne 0) { throw "adb logcat -c завершился с ошибкой $LASTEXITCODE" }
    Write-Host "Буфер логов очищен." -ForegroundColor DarkGray
}

Write-Host "==> adb logcat -s POSTerminal:V AndroidRuntime:E   (Ctrl+C — остановить)" -ForegroundColor Cyan
Invoke-Adb logcat '-s' 'POSTerminal:V' 'AndroidRuntime:E'
