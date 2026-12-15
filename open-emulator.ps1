# Opens the "DotsTest" Android emulator (Pixel 6, Android 14) in a window,
# installs the newest APK from .\release\ and launches 1992 Games.
# Usage (PowerShell, from this folder):   .\open-emulator.ps1
# Add -NoInstall to just open the emulator.

param([switch]$NoInstall)

$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$sdk = 'D:\AndroidBuild\sdk'
$env:ANDROID_SDK_ROOT = $sdk
$adb = "$sdk\platform-tools\adb.exe"
$emulator = "$sdk\emulator\emulator.exe"

$running = (& $adb devices) -match 'emulator-\d+\s+device'
if (-not $running) {
    Write-Host 'Starting emulator (first boot takes ~30 s)...'
    Start-Process $emulator -ArgumentList '-avd', 'DotsTest', '-gpu', 'auto', '-no-snapshot-save'
    & $adb wait-for-device
    do { Start-Sleep -Seconds 2; $booted = (& $adb shell getprop sys.boot_completed) -match '1' } until ($booted)
    Write-Host 'Emulator ready.'
} else {
    Write-Host 'Emulator already running.'
}

if (-not $NoInstall) {
    $apk = Get-ChildItem release\*.apk | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $apk) { throw 'No APK in .\release — run .\build-apk.ps1 first.' }
    Write-Host "Installing $($apk.Name)..."
    & $adb install -r $apk.FullName | Out-Host
    & $adb shell am start -n com.sameerkhan.dotsandboxes/.MainActivity | Out-Null
    Write-Host '1992 Games launched.'
}
