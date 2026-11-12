param([string]$GradleUserHome)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments=@(); if($GradleUserHome){$gradleArguments=@('-g',$GradleUserHome)}
    & .\gradlew.bat @gradleArguments :lwjgl3:installDist
    if($LASTEXITCODE -ne 0){throw 'Desktop build failed'}
    $classes=Join-Path $repoRoot 'build/e3-smoke/classes'
    $output=Join-Path $repoRoot 'build/e3-smoke/screenshots'
    $saveDirectory=Join-Path $repoRoot ('build/e3-smoke/save-'+[guid]::NewGuid().ToString('N'))
    $libraries=Join-Path $repoRoot 'lwjgl3/build/install/pyralis/lib/*'
    $runtimeAssets=Join-Path $repoRoot 'lwjgl3/build/install/pyralis/assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$saveDirectory | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/E3DesktopSmoke.java
    if($LASTEXITCODE -ne 0){throw 'E3 smoke compilation failed'}
    Push-Location -LiteralPath $saveDirectory
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$saveDirectory" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" E3DesktopSmoke
        if($LASTEXITCODE -ne 0){throw 'E3 desktop smoke failed'}
    } finally {Pop-Location}
} finally {Pop-Location}
