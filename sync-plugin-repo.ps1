# Copies the signed plugin repository from the development build into the GitHub-ready folder.
# Usage:
#   .\sync-plugin-repo.ps1              # runs `gradlew publishRepo`, then copies
#   .\sync-plugin-repo.ps1 -NoBuild     # copies what is already in build\repo
param(
    [switch]$NoBuild,
    [string]$Target = (Join-Path $PSScriptRoot 'Rule34Video-PipePipe-Plugins')
)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$buildRepo = Join-Path $project 'build\repo'

if (-not $NoBuild) {
    Push-Location $project
    try {
        & .\gradlew.bat publishRepo --console=plain
        if ($LASTEXITCODE -ne 0) { throw "gradlew publishRepo failed with exit code $LASTEXITCODE" }
    } finally {
        Pop-Location
    }
}
if (-not (Test-Path (Join-Path $buildRepo 'index.json'))) {
    throw "No build\repo\index.json found. Run publishRepo first (without -NoBuild)."
}

# Check the index against the packages before publishing.
$index = Get-Content (Join-Path $buildRepo 'index.json') -Raw -Encoding UTF8 | ConvertFrom-Json
foreach ($entry in $index.plugins) {
    $pkg = Join-Path $buildRepo $entry.package
    if (-not (Test-Path $pkg)) { throw "index.json lists $($entry.package) but it is not in build\repo" }
    $sha = (Get-FileHash $pkg -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($sha -ne $entry.sha256.ToLowerInvariant()) { throw "sha256 mismatch for $($entry.package)" }
    if ($entry.nsfw -ne $true) { throw "$($entry.pluginId) is not marked nsfw:true in index.json; use publishRepo, not :tools:index" }
}

New-Item -ItemType Directory -Force -Path $Target, (Join-Path $Target 'old_versions') | Out-Null
Copy-Item (Join-Path $buildRepo 'index.json') (Join-Path $Target 'index.json') -Force

$kept = @()
Get-ChildItem $buildRepo -Filter '*.ppp' -File | ForEach-Object {
    Copy-Item $_.FullName (Join-Path $Target $_.Name) -Force
    $kept += $_.Name
}
# Packages in the published folder that the new build no longer produces go to old_versions.
Get-ChildItem $Target -Filter '*.ppp' -File | Where-Object { $kept -notcontains $_.Name } | ForEach-Object {
    Move-Item $_.FullName (Join-Path $Target "old_versions\$($_.Name)") -Force
}

"Published to $Target"
Get-ChildItem $Target -File | Select-Object Name, Length
