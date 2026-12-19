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
    # Stop early with a clear message instead of waiting forever for a phone that does not exist.
    if (-not ((& $emulator -list-avds) -contains 'DotsTest')) {
        throw "The 'DotsTest' emulator is missing. Recreate it (see README, 'Emulator') and run this again."
    }
    Write-Host 'Starting emulator (first start ~2 min on this PC, later starts ~20 s from the saved snapshot)...'
    # Quick Boot: the emulator saves its state on close, so the next start resumes instead of booting.
    Start-Process $emulator -ArgumentList '-avd', 'DotsTest', '-gpu', 'auto', '-no-boot-anim', '-memory', '2048'
    $deadline = (Get-Date).AddMinutes(6)
    do {
        Start-Sleep -Seconds 3
        if ((Get-Date) -gt $deadline) { throw 'Emulator did not finish booting within 6 minutes. Close other apps (low RAM) and try again.' }
        # adb complains until the emulator appears; that is expected, so don't treat it as an error here.
        $ErrorActionPreference = 'Continue'
        $booted = ((& $adb shell getprop sys.boot_completed 2>$null) -join '') -match '1'
        $ErrorActionPreference = 'Stop'
    } until ($booted)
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
