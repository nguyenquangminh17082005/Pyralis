param([string]$GradleUserHome, [switch]$FromZip)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    $gradleArguments=@(); if($GradleUserHome){$gradleArguments=@('-g',$GradleUserHome)}
    $target=if($FromZip){':lwjgl3:distZip'}else{':lwjgl3:installDist'}
    & .\gradlew.bat @gradleArguments :core:test $target
    if($LASTEXITCODE -ne 0){throw 'Phase5 build/tests failed'}
    $classes=Join-Path $repoRoot 'build/phase5-smoke/classes'
    $output=Join-Path $repoRoot 'build/phase5-smoke/screenshots'
    $save=Join-Path $repoRoot ('build/phase5-smoke/save-'+[guid]::NewGuid().ToString('N'))
    $runtime=Join-Path $repoRoot 'lwjgl3/build/install/pyralis'
    if($FromZip){
        $unpack=Join-Path $repoRoot ('build/phase5-zip-'+[guid]::NewGuid().ToString('N'))
        $archive=Get-ChildItem (Join-Path $repoRoot 'lwjgl3/build/distributions/*.zip') | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        Expand-Archive -LiteralPath $archive.FullName -DestinationPath $unpack
        $runtime=(Get-ChildItem -LiteralPath $unpack -Directory | Select-Object -First 1).FullName
    }
    $libraries=Join-Path $runtime 'lib/*'
    $runtimeAssets=Join-Path $runtime 'assets'
    New-Item -ItemType Directory -Force -Path $classes,$output,$save | Out-Null
    $machine=[ordered]@{cpu=(Get-CimInstance Win32_Processor | Select-Object -ExpandProperty Name); gpu=(Get-CimInstance Win32_VideoController | Select-Object Name,DriverVersion); os=(Get-CimInstance Win32_OperatingSystem | Select-Object Caption,Version,TotalVisibleMemorySize); fromZip=[bool]$FromZip}
    $machine | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $output 'machine.json') -Encoding utf8
    & javac --release 21 -encoding UTF-8 -cp $libraries -d $classes tools/Phase5DesktopSmoke.java core/src/test/java/io/github/pyralis/progression/CampaignPilot.java
    if($LASTEXITCODE -ne 0){throw 'Phase5 native tool compilation failed'}
    Push-Location -LiteralPath $save
    try {
        & java --enable-native-access=ALL-UNNAMED "-Dpyralis.assets=$runtimeAssets" "-Dpyralis.saveDir=$save" "-Dpyralis.smokeOutput=$output" -cp "$classes;$libraries" Phase5DesktopSmoke
        if($LASTEXITCODE -ne 0){throw 'Phase5 native smoke failed'}
    } finally {Pop-Location}
} finally {Pop-Location}
