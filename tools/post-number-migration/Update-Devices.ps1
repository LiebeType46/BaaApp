[CmdletBinding()]
param(
    [ValidateSet('Backup', 'Install', 'Verify')][string]$Action = 'Backup',
    [string[]]$Serial,
    [switch]$ServerUpdated,
    [string]$Adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe",
    [string]$Python = "$env:USERPROFILE/.cache/codex-runtimes/codex-primary-runtime/dependencies/python/python.exe",
    [string]$Apk,
    [string]$BackupRoot
)
$ErrorActionPreference = 'Stop'
$repo = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
if (!$Apk) { $Apk = Join-Path $repo 'app/build/outputs/apk/debug/app-debug.apk' }
if (!$BackupRoot) { $BackupRoot = Join-Path $repo '.local-migration-backups' }
$package = 'org.baanet.baaapp'
if (!(Test-Path -LiteralPath $Adb)) { throw "ADB not found: $Adb" }
if (!(Test-Path -LiteralPath $Python)) { throw 'Specify -Python with a Python 3 executable.' }
if ($Action -eq 'Install' -and (!$ServerUpdated -or !(Test-Path -LiteralPath $Apk))) {
    throw 'Install requires -ServerUpdated and a built APK. Update the server first.'
}
function Invoke-Adb([string[]]$Arguments) {
    $output = & $Adb @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $output" }
    return $output
}
function Save-Archive([string]$Device, [string]$Path) {
    $start = [Diagnostics.ProcessStartInfo]::new()
    $start.FileName = $Adb
    $start.Arguments = "-s $Device exec-out run-as $package tar -cf - databases files shared_prefs"
    $start.UseShellExecute = $false
    $start.CreateNoWindow = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $process = [Diagnostics.Process]::Start($start)
    $errors = $process.StandardError.ReadToEndAsync()
    try {
        $output = [IO.File]::Create($Path)
        try { $process.StandardOutput.BaseStream.CopyTo($output) } finally { $output.Dispose() }
        $process.WaitForExit()
        if ($process.ExitCode -ne 0) { throw "Backup failed: $($errors.Result)" }
    } finally { $process.Dispose() }
    if ((Get-Item -LiteralPath $Path).Length -lt 1024) { throw 'Empty backup' }
}
if (!$Serial) {
    $Serial = @(Invoke-Adb -Arguments @('devices') | ForEach-Object {
        if ($_ -match '^([A-Za-z0-9_.:-]+)\s+device$') { $Matches[1] }
    })
}
if ($Serial.Count -eq 0) { throw 'No authorized USB device. Connect a device and enable USB debugging.' }
foreach ($device in $Serial) {
    if ($device -notmatch '^[A-Za-z0-9_.:-]+$') { throw 'Invalid device serial' }
    Invoke-Adb -Arguments @('-s', $device, 'shell', 'run-as', $package, 'id') | Out-Null
    # Stop before backing up so SQLite and photos are captured consistently.
    Invoke-Adb -Arguments @('-s', $device, 'shell', 'am', 'force-stop', $package) | Out-Null
    $stamp = Get-Date -Format 'yyyyMMddHHmmssfff'
    $directory = Join-Path $BackupRoot "$device/$stamp-$Action"
    New-Item -ItemType Directory -Path $directory -Force | Out-Null
    $archive = Join-Path $directory 'app-data.tar'
    Save-Archive $device $archive
    & $Python (Join-Path $PSScriptRoot 'inspect_backup.py') $archive (Join-Path $directory 'report.json')
    if ($LASTEXITCODE -ne 0) { throw "Backup inspection failed: $device" }
    if ($Action -ne 'Verify') {
        $oldApks = @(Invoke-Adb -Arguments @('-s', $device, 'shell', 'pm', 'path', $package))
        $index = 0
        foreach ($remote in $oldApks) {
            if ($remote -match '^package:(.+)$') {
                Invoke-Adb -Arguments @('-s', $device, 'pull', $Matches[1].Trim(), (Join-Path $directory "old-$index.apk")) | Out-Null
                $index++
            }
        }
        if ($index -eq 0) { throw 'Old APK backup missing; refusing installation' }
    }
    $manifest = [ordered]@{ device = $device; action = $Action; package = $package; created = $stamp;
        archiveSha256 = (Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash }
    $manifest | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $directory 'manifest.json') -Encoding utf8
    Write-Host "Backup saved: $directory"
    if ($Action -eq 'Install') {
        Invoke-Adb -Arguments @('-s', $device, 'install', '-r', '-t', $Apk) | Out-Host
        Write-Host 'Updated without uninstalling. Open the app and run manual sync.'
    }
    if ($Action -eq 'Verify') {
        $report = Get-Content -LiteralPath (Join-Path $directory 'report.json') -Raw | ConvertFrom-Json
        if ($report.schemaVersion -ne 15) { throw 'Migration not started; open the updated app first.' }
        $baseline = Get-ChildItem -LiteralPath (Join-Path $BackupRoot $device) -Directory -Filter '*-Install' |
            Sort-Object Name -Descending | Select-Object -First 1
        if ($baseline) {
            $before = Get-Content -LiteralPath (Join-Path $baseline.FullName 'report.json') -Raw | ConvertFrom-Json
            if ($report.postCount -lt $before.postCount) { throw 'Post count decreased since installation; inspect before continuing.' }
            Write-Host "Posts before=$($before.postCount), after=$($report.postCount)"
            if ($report.missingPhotoCount -gt $before.missingPhotoCount) { Write-Warning 'More photo files are missing than before installation.' }
        }
        if (!$report.currentAccountPresent -or $report.uuidPendingCurrentAccount -ne 0) {
            Write-Warning 'Migration needs login/manual sync for this account. Other accounts/guest data also need separate verification.'
        } else { Write-Host 'Current account UUID association completed.' }
        Write-Host 'Verification stops the app. Reopen it normally.'
    }
}
