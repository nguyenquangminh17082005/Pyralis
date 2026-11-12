$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    New-Item -ItemType Directory -Force build/music-generator | Out-Null
    & javac --release 21 -encoding UTF-8 -d build/music-generator tools/RetroSynth.java tools/BuildAmbientMusic.java
    if($LASTEXITCODE -ne 0){throw 'Music generator compilation failed'}
    & java -cp build/music-generator BuildAmbientMusic
    if($LASTEXITCODE -ne 0){throw 'Music generation failed'}
} finally {Pop-Location}
