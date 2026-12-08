param([string]$GradleUserHome, [switch]$FromZip)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments=@(); if($GradleUserHome){$gradleArguments=@('-g',$GradleUserHome)}
    $target = if($FromZip){':lwjgl3:distZip'}else{':lwjgl3:installDist'}
    & .\gradlew.bat @gradleArguments $target
    if($LASTEXITCODE -ne 0){throw 'Desktop build failed'}
    $classes=Join-Path $repoRoot 'build/e5-smoke/classes'
    $output=Join-Path $repoRoot 'build/e5-smoke/screenshots'
    $saveDirectory=Join-Path $repoRoot ('build/e5-smoke/save-'+[guid]::NewGuid().ToString('N'))
    $runtimeRoot=Join-Path $repoRoot 'lwjgl3/build/install/pyralis'
    if($FromZip){
        $unpack=Join-Path $repoRoot ('build/e5-zip-'+[guid]::NewGuid().ToString('N'))
        $archive=Get-ChildItem (Join-Path $repoRoot 'lwjgl3/build/distributions/*.zip') | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        Expand-Archive -LiteralPath $archive.FullName -DestinationPath $unpack
        $runtimeRoot=(Get-ChildItem -LiteralPath $unpack -Directory | Select-Object -First 1).FullName
    }
    $libraries=Join-Path $runtimeRoot 'lib/*'
    $runtimeAssets=Join-Path $runtimeRoot 'assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$saveDirectory | Out-Null
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/E5DesktopSmoke.java
    if($LASTEXITCODE -ne 0){throw 'E5 smoke compilation failed'}
    Push-Location -LiteralPath $saveDirectory
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$saveDirectory" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" E5DesktopSmoke
        if($LASTEXITCODE -ne 0){throw 'E5 desktop smoke failed'}
    } finally {Pop-Location}
} finally {Pop-Location}
