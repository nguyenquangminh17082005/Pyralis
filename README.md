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

- The app opens the main menu. New Game selects Fighter/Mage; Continue restores the chapter checkpoint. Journal/settings and upgrade purchases are pending later E phases.
- WASD: move. Diagonal movement is normalized.
- Left mouse button: show the world-space aim point used by click-to-target combat. Combat itself belongs to the combat module and is not implemented here.
- Esc / Về menu: confirm return to the menu; a subsequent Continue restores the chapter checkpoint.

## E1 integration review

The `codex/integration-abcd` branch imports B/C/D source onto A's desktop foundation. The shared model/packages compile together; the playable scene still uses A's test map and placeholder player. Combat/AI/progression loops are not fully connected.

- [E1 validation](docs/e1-validation.md): 15 tests and a hidden-window native menu/New/Continue check.
- [B/C/D review requests](docs/review-requests/README.md): API gaps, owners, and review tracking.
- Run `.\tools\preview-e1.ps1` for the desktop check with an isolated save directory and screenshots.

## Project layout

- core: game-independent movement, input frame, Tiled map loading and collision.
- lwjgl3: desktop launcher and the first playable integration screen.
- assets/maps: placeholder room map, replaceable with Tiled-authored maps that keep the agreed layer names.
- docs/map-authoring.md: required Tiled layers, spawn object rules and desktop packaging notes.
- docs/part-a-checklist.md: scope and handoff checklist for member A.
- assets/textures/characters and assets/data/animations: normalized fighter/mage sheets and animation definitions.
- docs/character-assets.md: 64x64 frame layout, foot anchor, playback timing, B/E handoff and regeneration commands.
- art/previews/characters-animation.gif: walking and attack/cast preview; the runtime uses PNG, not GIF.
- docs/combat-effects.md: five combat VFX sheets, frame/anchor/timing contracts and regeneration commands.
- art/previews/combat-effects-animation.gif: character and combat VFX preview for B/E.
- docs/enemy-assets.md: three ordinary enemies, 64x64 frames and C/E AI-animation handoff.
- art/previews/enemies-animation.gif: walking in both directions, telegraph, attack and recovery preview.
- docs/boss-assets.md: three bosses, 96x96 frames, ability bindings and phase timing handoff.
- art/previews/bosses-animation.gif: boss movement and primary/secondary ability-pose preview.
- docs/ui-assets.md: 21 pixel icons, four equipment tiers, Scene2D Skin, Vietnamese fonts and runnable HUD/shop preview.
- docs/item-balance.md: proposed prices/stats/rewards; Bronze starter equipment, Silver/Gold/Diamond shop upgrades.
- assets/ui and assets/data/items.json: UI runtime assets and proposed item definitions. Run tools/preview-ui.ps1 for the separate design demo.
- docs/title-font.md: original Pyralis Ember pixel title fonts with Vietnamese glyphs; body text remains Noto Sans.
- docs/sound-effects.md: 20 lightweight synthesized retro SFX, event bindings and proposed mix settings.
- tools/preview-title-audio.ps1: clickable soundboard and font specimen; tools/build-title-audio.ps1 regenerates these assets.
- docs/part-e-phases.md: five implementation phases for E, with task checklists, B/C/D dependencies and acceptance criteria.
- docs/integration-decisions.md: confirmed mechanics, imported source SHAs, E1 status and API contracts still needed from B/C/D.

`docs/SPEC_PYRALIS.md` is the review snapshot of the shared SPEC v1.0 (12/11/2026), copied from the parent workspace specification. Keep the two copies synchronized when changing confirmed mechanics.
