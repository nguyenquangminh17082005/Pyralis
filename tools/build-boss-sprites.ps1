param([switch]$CheckOnly)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/boss-sprite-tools'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -d $classes tools/SpriteGifWriter.java tools/BossSpriteAssets.java tools/BossSpritePreview.java tools/BuildBossSprites.java
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    $toolArgs = @('-cp', $classes, 'BuildBossSprites')
    if ($CheckOnly) { $toolArgs += '--check' }
    & java @toolArgs
    if ($LASTEXITCODE -ne 0) { throw 'Boss sprite generation or validation failed' }
} finally {
    Pop-Location
}
