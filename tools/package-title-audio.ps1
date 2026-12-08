$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zipPath = Join-Path $repoRoot 'art/exports/title-sfx-assets-v1.zip'
    if (Test-Path -LiteralPath $zipPath) { throw 'Archive already exists; choose a new version instead of overwriting.' }
    $entries = [ordered]@{}
    foreach ($dir in @('assets/ui','assets/audio/sfx','art/source/fonts')) {
        foreach ($file in Get-ChildItem -LiteralPath $dir -File -Recurse) {
            $relative = $file.FullName.Substring($repoRoot.Length + 1).Replace('\','/')
            $entries[$relative] = $file.FullName
        }
    }
    $files = @('assets/data/audio.json','docs/title-font.md','docs/sound-effects.md','docs/credits.md','art/exports/FONT-SFX-HANDOFF.txt',
        'tools/TitleGlyphs.java','tools/TitleFontBuilder.java','tools/UiFontBuilder.java','tools/UiSkinDefinition.java',
        'tools/RetroSynth.java','tools/SfxCatalog.java','tools/BuildSfx.java','tools/BuildTitleAudio.java','tools/CheckTitleAudio.java',
        'tools/TitleAudioPreview.java','tools/build-title-audio.ps1','tools/preview-title-audio.ps1','tools/package-title-audio.ps1',
        'art/previews/title-audio-preview.png','art/previews/sfx-reel.wav','art/previews/sfx-reel-order.md','art/previews/sfx-validation.csv')
    foreach ($file in $files) { $entries[$file] = (Get-Item -LiteralPath $file).FullName }
    $entries['SPEC_PYRALIS.md'] = (Get-Item -LiteralPath '../SPEC_PYRALIS.md').FullName
    $zip = [IO.Compression.ZipFile]::Open($zipPath,[IO.Compression.ZipArchiveMode]::Create)
    try { foreach ($pair in $entries.GetEnumerator()) { [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$pair.Value,$pair.Key,[IO.Compression.CompressionLevel]::Optimal) | Out-Null } }
    finally { $zip.Dispose() }
    $zip = [IO.Compression.ZipFile]::OpenRead($zipPath)
    try {
        if ($zip.Entries.Count -ne $entries.Count) { throw 'Archive entry count mismatch' }
        foreach ($entry in $zip.Entries) {
            $stream = $entry.Open()
            $sha = [Security.Cryptography.SHA256]::Create()
            try { $actual = [BitConverter]::ToString($sha.ComputeHash($stream)).Replace('-','') }
            finally { $stream.Dispose(); $sha.Dispose() }
            $expected = (Get-FileHash -LiteralPath $entries[$entry.FullName] -Algorithm SHA256).Hash
            if ($actual -ne $expected) { throw "Archive hash mismatch: $($entry.FullName)" }
        }
        Write-Host "Verified $($zip.Entries.Count) entries: $zipPath"
    } finally { $zip.Dispose() }
} finally { Pop-Location }
