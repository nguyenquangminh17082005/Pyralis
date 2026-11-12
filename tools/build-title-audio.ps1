$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/title-audio-tools'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -d $classes tools/TitleGlyphs.java tools/TitleFontBuilder.java tools/UiFontBuilder.java tools/UiSkinDefinition.java tools/RetroSynth.java tools/SfxCatalog.java tools/BuildSfx.java tools/BuildTitleAudio.java tools/BuildAmbientMusic.java
    if ($LASTEXITCODE -ne 0) { throw 'Title/audio tool compilation failed' }
    & java -cp $classes BuildTitleAudio
    if ($LASTEXITCODE -ne 0) { throw 'Title/audio generation failed' }
    & java -cp $classes BuildAmbientMusic
    if ($LASTEXITCODE -ne 0) { throw 'Music generation failed' }
} finally { Pop-Location }
