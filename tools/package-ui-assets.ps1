$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zipPath = Join-Path $repoRoot 'art/exports/ui-items-assets-v1.zip'
    if (Test-Path -LiteralPath $zipPath) { throw 'Archive already exists; choose a new version instead of overwriting.' }
    $entries = [ordered]@{}
    foreach ($dir in @('assets/ui','art/source/ui')) {
        foreach ($file in Get-ChildItem -LiteralPath $dir -File -Recurse) {
            $relative = $file.FullName.Substring($repoRoot.Length + 1).Replace('\','/')
            $entries[$relative] = $file.FullName
        }
    }
    $files = @('assets/data/items.json','docs/ui-assets.md','docs/item-balance.md','docs/credits.md','art/exports/UI-ITEMS-HANDOFF.txt',
        'tools/UiItemCatalog.java','tools/UiAtlasBuilder.java','tools/UiFontBuilder.java','tools/TitleGlyphs.java','tools/TitleFontBuilder.java','tools/UiSkinDefinition.java','tools/BuildUiKit.java',
        'tools/PyralisUiDemo.java','tools/UiDemoViews.java','tools/UiShopView.java','tools/UiKitCheck.java',
        'tools/build-ui-kit.ps1','tools/preview-ui.ps1','tools/package-ui-assets.ps1')
    foreach ($name in @('ui-hud','ui-boss-hud','ui-shop-fighter','ui-shop-mage','ui-components')) { $files += "art/previews/$name.png" }
    foreach ($name in @('characters/fighter','characters/mage','enemies/ash-soldier','enemies/cinder-archer','enemies/lost-priest','bosses/ash-gate-warden')) { $files += "assets/textures/$name.png" }
    foreach ($file in $files) { $entries[$file] = (Get-Item -LiteralPath $file).FullName }
    $entries['SPEC_PYRALIS.md'] = (Get-Item -LiteralPath '../SPEC_PYRALIS.md').FullName
    $zip = [IO.Compression.ZipFile]::Open($zipPath, [IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($pair in $entries.GetEnumerator()) {
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,$pair.Value,$pair.Key,[IO.Compression.CompressionLevel]::Optimal) | Out-Null
        }
    } finally { $zip.Dispose() }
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
