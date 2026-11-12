param([switch]$Capture)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $classes = 'build/ui-kit-tools'
    $libraries = 'lwjgl3/build/install/pyralis/lib/*'
    if (!(Test-Path 'lwjgl3/build/install/pyralis/lib/gdx-1.14.2.jar')) {
        & .\gradlew.bat :lwjgl3:installDist
        if ($LASTEXITCODE -ne 0) { throw 'Desktop dependencies build failed' }
    }
    New-Item -ItemType Directory -Path $classes -Force | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/UiItemCatalog.java tools/UiFontBuilder.java tools/UiKitCheck.java tools/PyralisUiDemo.java tools/UiDemoViews.java tools/UiShopView.java
    if ($LASTEXITCODE -ne 0) { throw 'UI preview compilation failed' }
    $previewArgs = @()
    if ($Capture) { $previewArgs += '--capture' }
    & java --enable-native-access=ALL-UNNAMED -cp "$classes;$libraries" PyralisUiDemo @previewArgs
    if ($LASTEXITCODE -ne 0) { throw 'UI preview failed' }
} finally { Pop-Location }
