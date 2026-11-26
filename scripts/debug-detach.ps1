# Завершение JDWP-отладки: снять проброс порта и режим ожидания отладчика.
# Конфигурация запуска: .run\Отладка - отсоединиться.run.xml

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

$port = 8700
$pkg = 'ru.posterminal'

$existing = (Invoke-Adb forward '--list') -join "`n"
if ($existing -match "tcp:$port") { Invoke-Adb forward '--remove' "tcp:$port" | Out-Null }
Invoke-Adb shell am clear-debug-app | Out-Null
Invoke-Adb shell am force-stop $pkg | Out-Null

Write-Host "Проброс tcp:$port снят, приложение $pkg остановлено." -ForegroundColor Green
