# Signs release/<version>/unsigned.apk and checks that it has the same key as the versions people already have.
# The password is typed into apksigner itself; this script never sees or stores it.
param([string]$Key, [string]$KsPass)
$ErrorActionPreference = 'Stop'
$owner = '2f963843998865c3ddb8aabe06a03c2db4c69b55033f08855fed74830a953c27' # certificate of the public version 2.2.0

$root    = Split-Path $PSScriptRoot
$folder  = Get-ChildItem "$root\release" -Directory | Where-Object { Test-Path "$($_.FullName)\unsigned.apk" } |
           Sort-Object { [version]$_.Name } | Select-Object -Last 1
if (-not $folder) { Write-Host 'There is no release/<version>/unsigned.apk yet.' -ForegroundColor Red; exit 1 }
$java    = "$HOME\.jdks\jbr-17.0.14\bin\java.exe", "$env:ProgramFiles\Android\Android Studio\jbr\bin\java.exe" |
           Where-Object { Test-Path $_ } | Select-Object -First 1
$tools   = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Sort-Object { [version]($_.Name -replace '-.*') } | Select-Object -Last 1
$signer  = "$($tools.FullName)\lib\apksigner.jar"
$out     = "$($folder.FullName)\BhagwatGita_v$($folder.Name).apk"

if (-not $Key) {
    Add-Type -AssemblyName System.Windows.Forms
    $pick = New-Object System.Windows.Forms.OpenFileDialog
    $pick.Title = 'Choose the key file you used for version 2.2.0'
    $pick.Filter = 'Key files (*.jks;*.keystore;*.p12)|*.jks;*.keystore;*.p12|All files|*.*'
    if ($pick.ShowDialog() -ne 'OK') { Write-Host 'Nothing was chosen.'; exit 1 }
    $Key = $pick.FileName
}
Write-Host "Version $($folder.Name). Type the password of the key; it stays invisible while you type."
$arguments = @('-jar', $signer, 'sign', '--ks', $Key, '--out', $out)
if ($KsPass) { $arguments += '--ks-pass', $KsPass }
& $java @arguments "$($folder.FullName)\unsigned.apk"
if ($LASTEXITCODE -ne 0) { Write-Host 'Signing did not work: wrong password or wrong file?' -ForegroundColor Red; exit 1 }

Remove-Item "$out.idsig" -ErrorAction SilentlyContinue
$certificate = (& $java -jar $signer verify --print-certs $out) -join "`n"
if ($LASTEXITCODE -ne 0 -or $certificate -notmatch $owner) {
    Remove-Item $out
    Write-Host 'This is a different key from version 2.2.0, so people could not update. Please choose the other key file.' -ForegroundColor Red
    exit 1
}
Write-Host "DONE. The signed app is ready: $out" -ForegroundColor Green
