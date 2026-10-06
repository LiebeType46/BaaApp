[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$BackupDirectory,
    [Parameter(Mandatory)][string]$Serial,
    [switch]$ConfirmDataReplacement,
    [string]$Adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
)
$ErrorActionPreference = 'Stop'
if (!$ConfirmDataReplacement) { throw 'Restoration replaces the DB/settings with this snapshot. Specify -ConfirmDataReplacement.' }
if ($Serial -notmatch '^[A-Za-z0-9_.:-]+$') { throw 'Invalid serial' }
$backup = [IO.Path]::GetFullPath($BackupDirectory)
$archive = Join-Path $backup 'app-data.tar'
$manifest = Get-Content -LiteralPath (Join-Path $backup 'manifest.json') -Raw | ConvertFrom-Json
if ($manifest.device -ne $Serial -or $manifest.package -ne 'org.baanet.baaapp') { throw 'Backup belongs to a different device/package.' }
if ((Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash -ne $manifest.archiveSha256) { throw 'Backup checksum mismatch.' }
$apks = @(Get-ChildItem -LiteralPath $backup -Filter 'old-*.apk' | Sort-Object Name | Select-Object -ExpandProperty FullName)
if ($apks.Count -eq 0) { throw 'Original APK backup not found.' }
$package = 'org.baanet.baaapp'
function Invoke-Adb([string[]]$Arguments) {
    $output = & $Adb @Arguments 2>&1
    if ($LASTEXITCODE -ne 0) { throw "ADB failed: $output" }
    return $output
}
$installed = Invoke-Adb -Arguments @('-s', $Serial, 'shell', 'pm', 'list', 'packages', $package)
& $Adb -s $Serial shell run-as $package test -f databases/locations.db 2>$null
$hasDatabase = $LASTEXITCODE -eq 0
if ("$installed" -match 'package:org\.baanet\.baaapp' -and $hasDatabase) {
    # Preserve newer posts/settings before replacing the snapshot.
    & (Join-Path $PSScriptRoot 'Update-Devices.ps1') -Action Backup -Serial $Serial -Adb $Adb
}
if ($apks.Count -eq 1) {
    Invoke-Adb -Arguments @('-s', $Serial, 'install', '-r', '-d', '-t', $apks[0]) | Out-Host
} else {
    Invoke-Adb -Arguments (@('-s', $Serial, 'install-multiple', '-r', '-d', '-t') + $apks) | Out-Host
}
Invoke-Adb -Arguments @('-s', $Serial, 'shell', 'am', 'force-stop', $package) | Out-Null
Invoke-Adb -Arguments @('-s', $Serial, 'shell', 'run-as', $package, 'rm', '-f',
    'databases/locations.db', 'databases/locations.db-journal', 'databases/locations.db-wal', 'databases/locations.db-shm') | Out-Null
$start = [Diagnostics.ProcessStartInfo]::new()
$start.FileName = $Adb
$start.Arguments = "-s $Serial exec-in run-as $package tar -xf -"
$start.UseShellExecute = $false
$start.CreateNoWindow = $true
$start.RedirectStandardInput = $true
$start.RedirectStandardOutput = $true
$start.RedirectStandardError = $true
$process = [Diagnostics.Process]::Start($start)
$output = $process.StandardOutput.ReadToEndAsync()
$errors = $process.StandardError.ReadToEndAsync()
try {
    $input = [IO.File]::OpenRead($archive)
    try {
        $input.CopyTo($process.StandardInput.BaseStream)
    } catch {
        $process.StandardInput.Close()
        $process.WaitForExit()
        throw "Restore stream failed: $($errors.Result) $($output.Result)"
    } finally { $input.Dispose() }
    $process.StandardInput.Close()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw "Restore failed: $($errors.Result) $($output.Result)" }
} finally { $process.Dispose() }
Write-Host "Original APK and data restored for $Serial. Open the app normally."
