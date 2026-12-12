# Windows packaging for the standalone development branch.
[CmdletBinding()]
param([string]$BuildDir)
$ErrorActionPreference = 'Stop'
$project = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$cache = Join-Path $env:USERPROFILE 'AppData\Local\HongguoDev'
if (Test-Path -LiteralPath "$cache\jdk\bin\java.exe") { $env:JAVA_HOME = "$cache\jdk" }
if (Test-Path -LiteralPath "$cache\sdk\platforms\android-34\android.jar") { $env:ANDROID_HOME = "$cache\sdk" }
$gradle = Join-Path $project 'gradlew.bat'
if (Test-Path -LiteralPath "$cache\gradle\bin\gradle.bat") {
    $gradle = "$cache\gradle\bin\gradle.bat"
    $env:GRADLE_USER_HOME = "$cache\gradle-cache"
}
if (-not $env:JAVA_HOME -or -not $env:ANDROID_HOME) { throw 'Set JAVA_HOME and ANDROID_HOME first.' }
if (-not $BuildDir) {
    $BuildDir = Join-Path $project 'app\build'
    if ($project -match '[^\x00-\x7F]') {
        $BuildDir = Join-Path ([IO.Path]::GetPathRoot($project)) 'tmp\QingTiao\outputs\app'
    }
}
$BuildDir = [IO.Path]::GetFullPath($BuildDir)
Push-Location -LiteralPath $project
try {
    & $gradle --console=plain --max-workers=6 '-Pandroid.overridePathCheck=true' "-PqingTiaoBuildDir=$BuildDir" '-PhongguoServer=' testDebugUnitTest lintDebug assembleRelease
    if ($LASTEXITCODE) { throw 'Build or checks failed.' }
    & "$PSScriptRoot\sign-local.ps1" -ReleaseDir (Join-Path $BuildDir 'outputs\apk\release')
} finally {
    Pop-Location
}
