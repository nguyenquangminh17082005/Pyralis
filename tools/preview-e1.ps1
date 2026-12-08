param([string]$GradleUserHome)
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments = @()
    if ($GradleUserHome) { $gradleArguments = @('-g', $GradleUserHome) }
    & .\gradlew.bat @gradleArguments :lwjgl3:installDist
    if ($LASTEXITCODE -ne 0) { throw 'Desktop build failed' }
    $classes = Join-Path $repoRoot 'build/e1-smoke/classes'
    $output = Join-Path $repoRoot 'build/e1-smoke/screenshots'
    $saveDirectory = Join-Path $repoRoot ('build/e1-smoke/save-' + [guid]::NewGuid().ToString('N'))
    $libraries = Join-Path $repoRoot 'lwjgl3/build/install/pyralis/lib/*'
    $runtimeAssets = Join-Path $repoRoot 'lwjgl3/build/install/pyralis/assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$saveDirectory | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/E1DesktopSmoke.java
    if ($LASTEXITCODE -ne 0) { throw 'E1 smoke compilation failed' }
    Push-Location -LiteralPath $saveDirectory
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$saveDirectory" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" E1DesktopSmoke
        if ($LASTEXITCODE -ne 0) { throw 'E1 desktop smoke failed' }
    } finally { Pop-Location }
} finally { Pop-Location }
