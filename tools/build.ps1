param([string[]]$GradleTasks = @('build'), [switch]$VerifyClient)
$ErrorActionPreference = 'Stop'
# Use the selected Java executable instead of an unrelated global JAVA_HOME.
$javaCommand = (Get-Command java -ErrorAction Stop).Source
$env:JAVA_HOME = Split-Path (Split-Path $javaCommand -Parent) -Parent
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if ($VerifyClient) { $GradleTasks += 'runClientGameTest' }
    & './gradlew.bat' @GradleTasks --console=plain --no-daemon
    $buildExitCode = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $buildExitCode
