# POSTerminal — сборка APK без Gradle и Android Studio.
# Конвейер: aapt2 link -> javac -> d8 -> zipalign -> apksigner.
#
# Использование:
#   .\build.ps1              # собрать out\POSTerminal.apk
#   .\build.ps1 -Install     # собрать и поставить на устройство через adb
#   .\build.ps1 -DebugMode   # APK с android:debuggable="true" (для JDWP-отладки)

param(
    [string]$Sdk = "",
    [string]$BuildTools = "35.0.0",
    [string]$Platform = "android-34",
    [switch]$Install,
    [switch]$DebugMode
)

$ErrorActionPreference = "Stop"
# Консоль IDE декодирует вывод как UTF-8 — без этого кириллица в логе сборки ломается.
try { [Console]::OutputEncoding = New-Object Text.UTF8Encoding($false) } catch { }

if (-not $Sdk) {
    $Sdk = Join-Path $env:USERPROFILE "AppData\Local\Android\Sdk"
}

$root      = $PSScriptRoot
$bt        = Join-Path $Sdk "build-tools\$BuildTools"
$androidJar = Join-Path $Sdk "platforms\$Platform\android.jar"
$srcDir    = Join-Path $root "app\src\main\java"
$manifest  = Join-Path $root "app\src\main\AndroidManifest.xml"
$buildDir  = Join-Path $root "build"
$outDir    = Join-Path $root "out"
$apkName   = "POSTerminal.apk"

foreach ($p in @($bt, $androidJar, $srcDir, $manifest)) {
    if (-not (Test-Path $p)) { throw "Не найдено: $p" }
}

function Step($text) { Write-Host "==> $text" -ForegroundColor Cyan }

if (Test-Path $buildDir) { Remove-Item $buildDir -Recurse -Force }
if (-not (Test-Path $outDir)) { New-Item $outDir -ItemType Directory | Out-Null }
$classesDir = Join-Path $buildDir "classes"
$dexDir     = Join-Path $buildDir "dex"
New-Item $classesDir, $dexDir -ItemType Directory -Force | Out-Null

# --- 1. Ресурсы и манифест ---------------------------------------------------
$baseApk = Join-Path $buildDir "base.apk"
Step "aapt2 link"
$aaptExtra = @()
if ($DebugMode) { $aaptExtra += '--debug-mode' }
& "$bt\aapt2.exe" link -o $baseApk -I $androidJar --manifest $manifest `
    --min-sdk-version 26 --target-sdk-version 30 --version-code 4 --version-name "0.4" @aaptExtra
if ($LASTEXITCODE -ne 0) { throw "aapt2 link завершился с ошибкой $LASTEXITCODE" }

# --- 2. Компиляция Kotlin -----------------------------------------------------
$jarFile = Join-Path $buildDir "classes.jar"
$stdlib = Join-Path $root "tools\kotlinc\lib\kotlin-stdlib.jar"
if (-not (Test-Path (Join-Path $root "tools\kotlinc\bin\kotlinc.bat"))) {
    throw "kotlinc не найден в tools\kotlinc (скачайте kotlin-compiler-2.1.0.zip и распакуйте туда)"
}
Step "kotlinc"
$sources = @(Get-ChildItem $srcDir -Recurse -Filter *.kt | ForEach-Object { $_.FullName })
& "$root\tools\kotlinc\bin\kotlinc.bat" -nowarn -jvm-target 1.8 -no-jdk -classpath $androidJar -d $jarFile $sources
if ($LASTEXITCODE -ne 0) { throw "kotlinc завершился с ошибкой $LASTEXITCODE" }

# --- 3. DEX -------------------------------------------------------------------
Step "d8"
& "$bt\d8.bat" --release --lib $androidJar --min-api 26 --output $dexDir $jarFile $stdlib
if ($LASTEXITCODE -ne 0) { throw "d8 завершился с ошибкой $LASTEXITCODE" }

# --- 4. classes.dex внутрь APK ----------------------------------------------
Step "вставка classes.dex"
$dexFile = Join-Path $dexDir "classes.dex"
if (-not (Test-Path $dexFile)) { throw "d8 не создал classes.dex" }

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($baseApk, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    $old = $zip.GetEntry("classes.dex")
    if ($old) { $old.Delete() }
    $entry = $zip.CreateEntry("classes.dex", [System.IO.Compression.CompressionLevel]::Optimal)
    $stream = $entry.Open()
    try {
        $bytes = [System.IO.File]::ReadAllBytes($dexFile)
        $stream.Write($bytes, 0, $bytes.Length)
    } finally { $stream.Dispose() }
} finally { $zip.Dispose() }

# --- 5. Выравнивание и подпись ----------------------------------------------
$alignedApk = Join-Path $buildDir "aligned.apk"
Step "zipalign"
& "$bt\zipalign.exe" -f -p 4 $baseApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign завершился с ошибкой $LASTEXITCODE" }

$keystore = Join-Path $root "debug.keystore"
if (-not (Test-Path $keystore)) {
    Step "генерация debug-ключа"
    & keytool -genkeypair -v -keystore $keystore -storepass android -alias androiddebugkey `
        -keypass android -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=Android Debug,O=Android,C=US"
    if ($LASTEXITCODE -ne 0) { throw "keytool завершился с ошибкой $LASTEXITCODE" }
}

$outApk = Join-Path $outDir $apkName
Step "apksigner"
& "$bt\apksigner.bat" sign --ks $keystore --ks-pass pass:android `
    --key-pass pass:android --ks-key-alias androiddebugkey --out $outApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner завершился с ошибкой $LASTEXITCODE" }

& "$bt\apksigner.bat" verify --print-certs $outApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify не прошёл" }

$size = [math]::Round((Get-Item $outApk).Length / 1KB, 1)
Write-Host ""
Write-Host "Готово: $outApk ($size КБ)" -ForegroundColor Green

if ($Install) {
    Step "adb install"
    & adb install -r $outApk
    if ($LASTEXITCODE -ne 0) { throw "adb install завершился с ошибкой $LASTEXITCODE" }
}
