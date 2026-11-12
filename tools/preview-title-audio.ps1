param([switch]$Capture)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/title-audio-tools'
    $libraries = 'lwjgl3/build/install/pyralis/lib/*'
    if (!(Test-Path 'lwjgl3/build/install/pyralis/lib/gdx-1.14.2.jar')) {
        & .\gradlew.bat :lwjgl3:installDist
        if ($LASTEXITCODE -ne 0) { throw 'Desktop dependencies build failed' }
    }
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/TitleGlyphs.java tools/UiFontBuilder.java tools/SfxCatalog.java tools/RetroSynth.java tools/CheckTitleAudio.java tools/TitleAudioPreview.java
    if ($LASTEXITCODE -ne 0) { throw 'Title/audio preview compilation failed' }
    $previewArgs = @()
    if ($Capture) { $previewArgs += '--capture' }
    & java --enable-native-access=ALL-UNNAMED -cp "$classes;$libraries" TitleAudioPreview @previewArgs
    if ($LASTEXITCODE -ne 0) { throw 'Title/audio preview failed' }
} finally { Pop-Location }
