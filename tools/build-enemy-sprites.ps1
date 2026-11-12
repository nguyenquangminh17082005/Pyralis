param([switch]$CheckOnly)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/enemy-sprite-tools'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -d $classes tools/SpriteGifWriter.java tools/EnemySpriteAssets.java tools/EnemySpritePreview.java tools/BuildEnemySprites.java
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    $toolArgs = @('-cp', $classes, 'BuildEnemySprites')
    if ($CheckOnly) { $toolArgs += '--check' }
    & java @toolArgs
    if ($LASTEXITCODE -ne 0) { throw 'Enemy sprite generation or validation failed' }
} finally {
    Pop-Location
}
