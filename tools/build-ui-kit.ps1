$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/ui-kit-tools'
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -d $classes tools/UiAtlasBuilder.java tools/UiFontBuilder.java tools/TitleGlyphs.java tools/TitleFontBuilder.java tools/UiSkinDefinition.java tools/UiItemCatalog.java tools/BuildUiKit.java
    if ($LASTEXITCODE -ne 0) { throw 'UI tool compilation failed' }
    & java -cp $classes BuildUiKit
    if ($LASTEXITCODE -ne 0) { throw 'UI asset build failed' }
} finally { Pop-Location }
