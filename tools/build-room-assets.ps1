$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
Push-Location -LiteralPath $repoRoot
try {
    New-Item -ItemType Directory -Force build/room-tools | Out-Null
    & javac --release 21 -encoding UTF-8 -d build/room-tools core/src/main/java/io/github/pyralis/world/WorldPoint.java core/src/main/java/io/github/pyralis/world/RoomTemplate.java core/src/main/java/io/github/pyralis/world/RoomTemplates.java tools/BuildRoomTiles.java
    if($LASTEXITCODE -ne 0){throw 'Room authoring compilation failed'}
    & java -cp build/room-tools BuildRoomTiles
    if($LASTEXITCODE -ne 0){throw 'Room asset generation failed'}
} finally { Pop-Location }
