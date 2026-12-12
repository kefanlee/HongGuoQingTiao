# Publish a signed release from a clean checkout of kefanlee/HongGuoQingTiao.
[CmdletBinding()]
param([string]$BuildDir, [string]$NotesFile)
$ErrorActionPreference = 'Stop'
$repo = 'kefanlee/HongGuoQingTiao'
$cert = '293b7c977f26b0d34c4e35e0bbf4b7f50562d472ed9959f73b78572034282335'
$cache = Join-Path $env:USERPROFILE 'AppData\Local\HongguoDev'
$gh = Join-Path $cache 'gh\bin\gh.exe'
if (-not (Test-Path -LiteralPath $gh)) { $gh = (Get-Command gh -ErrorAction Stop).Source }

function Invoke-ReleaseGitHub {
    & $gh @args
    if ($LASTEXITCODE) { throw 'GitHub request failed. Check authentication and existing drafts.' }
}

function Read-AndroidVersion([string]$Text) {
    if ($Text -notmatch 'versionName\s*=\s*"(\d+\.\d+\.\d+)"') { throw 'Expected versionName x.y.z.' }
    $name = $Matches[1]
    if ($Text -notmatch 'versionCode\s*=\s*(\d+)') { throw 'Missing versionCode.' }
    return [pscustomobject]@{ Name = $name; Code = [int]$Matches[1] }
}

Push-Location -LiteralPath (Join-Path $PSScriptRoot '..')
try {
    $head = git rev-parse HEAD
    if ($LASTEXITCODE -or -not $head) { throw 'Not a Git checkout.' }
    $changes = git status --porcelain
    if ($LASTEXITCODE -or $changes) { throw 'Commit your changes before releasing.' }
    $main = Invoke-ReleaseGitHub api "repos/$repo/commits/main" --jq .sha
    if ($head -ne $main) { throw 'First push this commit to the repository main branch.' }
    $version = Read-AndroidVersion (Get-Content -Raw -LiteralPath 'app/build.gradle.kts')
    $tag = "v$($version.Name)"
    if (-not $NotesFile) { $NotesFile = "docs/releases/$tag.md" }
    if (-not (Test-Path -LiteralPath $NotesFile -PathType Leaf)) { throw "Missing $NotesFile" }
    $releases = Invoke-ReleaseGitHub api "repos/$repo/releases?per_page=100" | ConvertFrom-Json
    if ($releases.tag_name -contains $tag) { throw "A release or draft for $tag already exists." }
    $previous = $releases | Where-Object { -not $_.draft -and -not $_.prerelease } | Select-Object -First 1
    if ($previous) {
        $ref = [Uri]::EscapeDataString($previous.tag_name)
        $source = Invoke-ReleaseGitHub api -H 'Accept: application/vnd.github.raw+json' "repos/$repo/contents/app/build.gradle.kts?ref=$ref"
        $old = Read-AndroidVersion ($source -join [Environment]::NewLine)
        if ($version.Code -le $old.Code -or [version]$version.Name -le [version]$old.Name) {
            throw 'Increase both versionCode and versionName.'
        }
    }
    if (-not (Test-Path -LiteralPath "$cache\signing\HongGuoQingTiao\qingtiao.p12")) {
        throw 'Restore the original release key before publishing.'
    }
    & "$PSScriptRoot\build-local.ps1" -BuildDir $BuildDir
    $name = "HongGuoQingTiao-$($version.Name).apk"
    $apk = "dist/$name"
    $signer = Join-Path $env:ANDROID_HOME 'build-tools\34.0.0\apksigner.bat'
    $signature = & $signer verify --print-certs $apk
    if ($LASTEXITCODE -or -not ($signature -match "certificate SHA-256 digest: $cert$")) {
        throw 'Unexpected APK signing certificate.'
    }
    $hash = (Get-FileHash -Algorithm SHA256 -LiteralPath $apk).Hash.ToLowerInvariant()
    if ((Get-Content -LiteralPath "$apk.sha256" -Raw).Trim() -ne "$hash  $name") { throw 'Bad checksum.' }
    $title = "红果轻跳 $tag"
    Invoke-ReleaseGitHub release create $tag $apk "$apk.sha256" --repo $repo --draft --target $head --title $title --notes-file $NotesFile
    $id = Invoke-ReleaseGitHub release view $tag --repo $repo --json databaseId --jq .databaseId
    $draft = Invoke-ReleaseGitHub api "repos/$repo/releases/$id" | ConvertFrom-Json
    $asset = $draft.assets | Where-Object { $_.name -eq $name }
    $checksum = $draft.assets | Where-Object { $_.name -eq "$name.sha256" }
    if (-not $draft.draft -or $draft.target_commitish -ne $head -or $asset.state -ne 'uploaded' -or
        $asset.digest -ne "sha256:$hash" -or $checksum.state -ne 'uploaded') {
        throw 'Draft validation failed. Inspect the draft on GitHub before publishing.'
    }
    Invoke-ReleaseGitHub release edit $tag --repo $repo --draft=false --latest
    Write-Output "https://github.com/$repo/releases/download/$tag/$name"
} finally {
    Pop-Location
}
