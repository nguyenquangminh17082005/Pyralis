param([switch]$CheckOnly)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/combat-effect-tools'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -d $classes tools/CombatEffectAssets.java tools/CombatEffectsPreview.java tools/BuildCombatEffects.java
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    $toolArgs = @('-cp', $classes, 'BuildCombatEffects')
    if ($CheckOnly) { $toolArgs += '--check' }
    & java @toolArgs
    if ($LASTEXITCODE -ne 0) { throw 'Combat effect generation or validation failed' }
} finally {
    Pop-Location
}
