param([string]$GradleUserHome)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments=@(); if($GradleUserHome){$gradleArguments=@('-g',$GradleUserHome)}
    & .\gradlew.bat @gradleArguments :core:test :lwjgl3:installDist
    if($LASTEXITCODE -ne 0){throw 'Phase2 build/tests failed'}
    $classes=Join-Path $repoRoot 'build/phase2-smoke/classes'
    $output=Join-Path $repoRoot 'build/phase2-smoke/screenshots'
    $save=Join-Path $repoRoot ('build/phase2-smoke/save-'+[guid]::NewGuid().ToString('N'))
    $runtime=Join-Path $repoRoot 'lwjgl3/build/install/pyralis'
    $libraries=Join-Path $runtime 'lib/*'
    $runtimeAssets=Join-Path $runtime 'assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$save | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/Phase2DesktopSmoke.java
    if($LASTEXITCODE -ne 0){throw 'Phase2 native tool compilation failed'}
    Push-Location -LiteralPath $save
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$save" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" Phase2DesktopSmoke
        if($LASTEXITCODE -ne 0){throw 'Phase2 native smoke failed'}
    } finally {Pop-Location}
} finally {Pop-Location}
