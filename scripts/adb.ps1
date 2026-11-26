# Общий помощник для скриптов запуска: находит adb и безопасно его вызывает.
# Подключать так:  . "$PSScriptRoot\adb.ps1"
# Затем:           Invoke-Adb devices          (код возврата — в $LASTEXITCODE)

# Консоль IDE декодирует вывод как UTF-8 — без этого кириллица превращается в кракозябры.
try { [Console]::OutputEncoding = New-Object Text.UTF8Encoding($false) } catch { }

$script:AdbPath = $null

function Get-Adb {
    if ($script:AdbPath) { return $script:AdbPath }

    $candidates = New-Object System.Collections.ArrayList

    # 1. Android SDK из стандартного расположения. Не полагаемся на $env:LOCALAPPDATA:
    #    в шелле агента он бывает пустым.
    $local = [Environment]::GetFolderPath('LocalApplicationData')
    if ($local) { [void]$candidates.Add((Join-Path $local 'Android\Sdk\platform-tools\adb.exe')) }
    if ($env:ANDROID_HOME)     { [void]$candidates.Add((Join-Path $env:ANDROID_HOME     'platform-tools\adb.exe')) }
    if ($env:ANDROID_SDK_ROOT) { [void]$candidates.Add((Join-Path $env:ANDROID_SDK_ROOT 'platform-tools\adb.exe')) }

    foreach ($c in $candidates) {
        if (Test-Path -LiteralPath $c) { $script:AdbPath = $c; return $script:AdbPath }
    }

    # 2. Что найдётся в PATH.
    $cmd = Get-Command adb.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($cmd) { $script:AdbPath = $cmd.Source; return $script:AdbPath }

    throw "adb не найден. Укажите путь в ANDROID_HOME или положите platform-tools в Android SDK."
}

function Get-ProjectRoot {
    return (Split-Path $PSScriptRoot -Parent)
}

# Обёртка над adb: вывод идёт потоком (logcat не буферизуется), но предупреждения adb
# в stderr не считаются ошибкой PowerShell — иначе при -ErrorActionPreference Stop
# скрипт падает на безобидном "Warning: Activity not started...".
# Код возврата adb остаётся в $LASTEXITCODE.
function Invoke-Adb {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$Arguments)

    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & (Get-Adb) @Arguments 2>&1 | ForEach-Object {
            if ($_ -is [System.Management.Automation.ErrorRecord]) {
                [Console]::Error.WriteLine($_.ToString())
            } else {
                $_
            }
        }
    } finally {
        $ErrorActionPreference = $prevEap
    }
}
