# Запуск установленного POSTerminal на подключённом устройстве.
# Конфигурация запуска: .run\Запустить приложение.run.xml

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

$component = 'ru.posterminal/.MainActivity'

Write-Host "==> adb shell am start -n $component" -ForegroundColor Cyan
Invoke-Adb shell am start -n $component
if ($LASTEXITCODE -ne 0) { throw "am start завершился с ошибкой $LASTEXITCODE" }
