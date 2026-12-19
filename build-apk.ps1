# Builds, tests and signs 1992 Games, then copies the APK (for sharing) and the
# AAB (for Google Play) into .\release\
# Usage (PowerShell, from this folder):   .\build-apk.ps1
#
# Before building an UPDATE: raise appVersionCode and appVersionName in app\build.gradle.kts
# and add a line to CHANGELOG.md. The version shown in the app updates automatically.

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

# Use the JDK 17 downloaded for this project when it is present (the system Java 8 is too old).
$localJdk = 'D:\AndroidBuild\jdk-17.0.21.1+2'
if (Test-Path "$localJdk\bin\java.exe") { $env:JAVA_HOME = $localJdk }

.\gradlew.bat testDebugUnitTest lintDebug assembleRelease bundleRelease --console=plain
if ($LASTEXITCODE -ne 0) { throw "Build failed (exit $LASTEXITCODE)" }

New-Item -ItemType Directory -Force release | Out-Null
$apk = Get-ChildItem app\build\outputs\apk\release\*.apk | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$target = Join-Path release ($apk.Name -replace '-release', '')
Copy-Item $apk.FullName $target -Force
Write-Host "`nAPK ready: $((Resolve-Path $target).Path)"

$aab = Get-ChildItem app\build\outputs\bundle\release\*.aab | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$aabTarget = Join-Path release ($aab.Name -replace '-release', '')
Copy-Item $aab.FullName $aabTarget -Force
Write-Host "AAB ready (upload this to Google Play): $((Resolve-Path $aabTarget).Path)"
