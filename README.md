# Pyralis

Top-down roguelite for the OOP course, built with Java 21, libGDX 1.14.2, Gradle and LWJGL3 3.4.3.

## Requirements

- JDK 21 or newer. Java sources target release 21.
- Windows for the supplied desktop commands.
- Internet access on the first build so Gradle can download dependencies.

LWJGL3 is pinned to 3.4.3 because libGDX 1.14.2 otherwise selects 3.3.3, which does not support running on Java 25 and newer. The Java source target remains 21 as agreed in the specification.

## Run and verify

From the repository root, run:

    .\gradlew.bat :lwjgl3:run
    .\gradlew.bat :core:test
    .\gradlew.bat build

To create a desktop distribution that runs outside the IDE:

    .\gradlew.bat :lwjgl3:distZip

The archive is written to lwjgl3/build/distributions. Extract it and run the pyralis.bat file under bin. The distribution contains the assets folder and requires a JDK/JRE 21 or newer on PATH.

## Controls in the current prototype

- WASD: move. Diagonal movement is normalized.
- Left mouse button: show the world-space aim point used by click-to-target combat. Combat itself belongs to the combat module and is not implemented here.

## Project layout

- core: game-independent movement, input frame, Tiled map loading and collision.
- lwjgl3: desktop launcher and the first playable integration screen.
- assets/maps: placeholder room map, replaceable with Tiled-authored maps that keep the agreed layer names.
- docs/map-authoring.md: required Tiled layers, spawn object rules and desktop packaging notes.
- docs/part-a-checklist.md: scope and handoff checklist for member A.

The shared game specification is currently stored one directory above this repository as SPEC_PYRALIS.md. Keep that file as the source of truth until the group moves an agreed copy into this repository.
