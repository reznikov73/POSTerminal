# Установка собранного APK на подключённое устройство (adb install -r).
# Конфигурация запуска: .run\Установить APK.run.xml

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

$apk = Join-Path (Get-ProjectRoot) 'out\POSTerminal.apk'
if (-not (Test-Path -LiteralPath $apk)) {
    throw "Нет APK: $apk — сначала выполните сборку (build.ps1)."
}

Write-Host "==> adb install -r $apk" -ForegroundColor Cyan
Invoke-Adb install '-r' $apk
if ($LASTEXITCODE -ne 0) { throw "adb install завершился с ошибкой $LASTEXITCODE" }
