# Что за устройство подключено, какая версия приложения и верны ли часы.
# Конфигурация запуска: .run\Инфо об устройстве.run.xml
#
# Часы важны: таймштампы в CSV берутся с устройства, поэтому сбитое время
# портит выгрузку для 1С.

. "$PSScriptRoot\adb.ps1"
$ErrorActionPreference = 'Stop'

Invoke-Adb devices '-l'
if ($LASTEXITCODE -ne 0) { throw "adb devices завершился с ошибкой $LASTEXITCODE" }

$online = @(Invoke-Adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice\s*$' })
if ($online.Count -eq 0) { throw "Нет подключённых устройств (adb devices пуст)." }

function Prop([string]$name) { (Invoke-Adb shell getprop $name) -join '' }

$model = Prop 'ro.product.model'
$release = Prop 'ro.build.version.release'
$sdk = Prop 'ro.build.version.sdk'
$deviceDate = ((Invoke-Adb shell date) -join '')

Write-Host ""
Write-Host "Модель:  $model" -ForegroundColor Green
Write-Host "Android: $release (SDK $sdk)" -ForegroundColor Green
Write-Host "Время:   $deviceDate" -ForegroundColor Green

$pkg = (Invoke-Adb shell dumpsys package ru.posterminal) -join "`n"
if ($pkg -match 'versionName=(\S+)') {
    Write-Host "POSTerminal установлена, versionName=$($Matches[1])" -ForegroundColor Green
} else {
    Write-Host "POSTerminal НЕ установлена на этом устройстве." -ForegroundColor Yellow
}

if ($deviceDate -and $deviceDate -notmatch [string](Get-Date).Year) {
    Write-Host ""
    Write-Host "ВНИМАНИЕ: часы устройства не совпадают с текущим годом —" -ForegroundColor Yellow
    Write-Host "таймштампы в CSV будут неверными. Включите автодату:" -ForegroundColor Yellow
    Write-Host "  adb shell settings put global auto_time 1" -ForegroundColor Yellow
}
