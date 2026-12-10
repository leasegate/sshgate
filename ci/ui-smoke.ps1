# For a CI runner: start the tray, unlock it, list its key over the agent pipe and sign with it through the
# approval window. Run against the JVM under the tracing agent, then against the native library.
param([Parameter(Mandatory)][string]$Name, [Parameter(Mandatory)][string]$Exe, [string[]]$AppArgs = @(), [string]$Pass = 'trialpassphrase')
$ErrorActionPreference = 'Stop'
$out = New-Item -ItemType Directory -Force "build\smoke\$Name"
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
$shell = New-Object -ComObject WScript.Shell
function Shot($label) {
    $b = [System.Windows.Forms.SystemInformation]::VirtualScreen
    $bmp = New-Object System.Drawing.Bitmap $b.Width, $b.Height
    [System.Drawing.Graphics]::FromImage($bmp).CopyFromScreen($b.Location, [System.Drawing.Point]::Empty, $b.Size)
    $bmp.Save("$out\$label.png")
}
function Type-In($keys) { $null = $shell.AppActivate($app.Id); Start-Sleep -Milliseconds 700; [System.Windows.Forms.SendKeys]::SendWait($keys) }

$start = @{ FilePath = $Exe; PassThru = $true; RedirectStandardOutput = "$out\stdout.txt"; RedirectStandardError = "$out\stderr.txt" }
if ($AppArgs) { $start.ArgumentList = $AppArgs }
$app = Start-Process @start
try {
    Start-Sleep 12; Shot '1-unlock'
    Type-In "$Pass{ENTER}"
    Start-Sleep 10; Shot '2-unlocked'
    $env:SSH_AUTH_SOCK = '//./pipe/leasegate-sshgate-agent'
    $listed = & "$env:SystemRoot\System32\OpenSSH\ssh-add.exe" -L
    "ssh-add -L: $listed"
    if ("$listed" -notmatch 'ssh-ed25519') { throw 'the agent does not list the key' }
    $data = "$out\data.txt"; Set-Content $data 'trial'
    $pub = "$env:USERPROFILE\leasegate\sshgate\keys\trial.pub"
    $sign = Start-Process "$env:SystemRoot\System32\OpenSSH\ssh-keygen.exe" -ArgumentList '-Y', 'sign', '-n', 'trial', '-f', "`"$pub`"", "`"$data`"" -PassThru -RedirectStandardError "$out\sign.txt"
    Start-Sleep 8; Shot '3-approval'
    Type-In '{F2}'
    Start-Sleep 3; Shot '4-after-f2'
    if (-not $sign.HasExited) { Type-In "$Pass{ENTER}"; Start-Sleep 5; Shot '5-after-passphrase' }
    if (-not (Test-Path "$data.sig")) { Get-Content "$out\sign.txt"; throw 'no signature' }
    'signed through the approval window'
} finally {
    Shot '9-end'
    if (-not $app.HasExited) { Stop-Process -Id $app.Id -Force }
    Get-Content "$out\stdout.txt", "$out\stderr.txt" -ErrorAction SilentlyContinue | Select-Object -First 60
}
if (Select-String -Quiet 'Unsupported\w*Error|Exception in thread|Missing\w*RegistrationError|NoSuchMethodError|ClassNotFoundException|UnsatisfiedLinkError' "$out\stderr.txt") { throw 'something is missing from the native image' }
