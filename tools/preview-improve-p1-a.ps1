param([string]$GradleUserHome)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments=@(); if($GradleUserHome){$gradleArguments=@('-g',$GradleUserHome)}
    & .\gradlew.bat @gradleArguments :core:test :lwjgl3:installDist
    if($LASTEXITCODE -ne 0){throw 'A Phase1 build/tests failed'}
    $classes=Join-Path $repoRoot 'build/improve-p1-a/classes'
    $output=Join-Path $repoRoot 'build/improve-p1-a/screenshots'
    $save=Join-Path $repoRoot ('build/improve-p1-a/save-'+[guid]::NewGuid().ToString('N'))
    $runtime=Join-Path $repoRoot 'lwjgl3/build/install/pyralis'
    $libraries=Join-Path $runtime 'lib/*'
    $runtimeAssets=Join-Path $runtime 'assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$save | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/ImproveP1ADesktopSmoke.java core/src/test/java/io/github/pyralis/progression/CampaignPilot.java
    if($LASTEXITCODE -ne 0){throw 'A Phase1 verification tool compilation failed'}
    Push-Location -LiteralPath $save
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$save" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" ImproveP1ADesktopSmoke
        if($LASTEXITCODE -ne 0){throw 'A Phase1 native verification failed'}
    } finally {Pop-Location}
} finally {Pop-Location}
