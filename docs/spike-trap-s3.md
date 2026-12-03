# Spike trap S3 — sprites and audio

Implemented 2026-12-04 on `codex/spike-trap-animation`, following S2 `72c0ae6`. PR #34 is not included.

## Runtime behavior

- Four 32x32 RGBA frames in `assets/sprites/hazards/spike-trap.png` (128x32 total). One texture per RoomWorldRenderer, Nearest filtering, shared by the 16 tiles, disposed with the renderer.
- WAITING/WARNING show holes only. Warning adds an orange tint, background and footprint outline. ACTIVE immediately shows a spike tip (frame 1), half height after .05 seconds, full height after .10 seconds. Recovery displays half/low/empty, fully empty before the .15-second movement lock ends. CLOSED draws nothing.
- Frame selection reads phase duration/remaining time only; no separate render delta, mutable animation clock or damage callback. The footprint remains the controller's zone. Actor sprites are drawn above the trap.
- `RoomAudioBridge` retains the warning cue and replaces the borrowed fire spell sound with `spike-activate`: original 0.20-second metal snap, mono 22050 Hz / 16-bit WAV. Existing scene/hazard/cycle dedupe, combat blocking and volume settings still apply. No cooldown movement sound.
- Audio catalog now contains 21 SFX plus one music WAV. Generator catalog and runtime catalog both include the new cue.

## Assets and reproduction

- Generated image source and exact prompt: `art/source/hazards/` (built-in OpenAI image_gen, transparent output).
- Standard crop/nearest normalization: `tools/NormalizeSpikeSheet.java`. Enlarged sheet and looping 4.30-second GIF in `art/previews/spike-trap-sheet.png` and `art/previews/spike-trap-animation.gif`. GIF illustrates frames/phase timing on a static footprint; it is not a capture of gameplay or trap movement.
- SFX recipe: `tools/SfxCatalog.java`, exported separately by `tools/SpikeTrapSound.java` using `RetroSynth`. No external audio sample. Credits updated in `assets/data/credits.txt` and `docs/credits.md`.

From repo root:

```powershell
javac -d build/spike-tools tools/NormalizeSpikeSheet.java tools/RetroSynth.java tools/SfxCatalog.java tools/SpikeTrapSound.java
java -cp build/spike-tools NormalizeSpikeSheet art/source/hazards/spike-trap-source.png
java -cp build/spike-tools SpikeTrapSound
```

## Verification

`./gradlew.bat -g ../.gradle-p2-a :core:test`: **184 tests, 0 failures, 0 errors, 0 skipped**.

Three new presentation tests verify phase frames, visible ACTIVE start, retraction before movement, pause freezing, dimensions/alpha/padded frame edges and distinct frames. One new audio bridge test verifies the selected cue, dedupe across frames/time, blocked event drop without replay, and no new playback after clear/dispose. Existing WAV tests verify all 22 files, PCM format, fades and no individual clipping. S1/S2 movement/combat/lifecycle regressions remain green.

The generated sheet and normalized enlarged sheet were visually inspected. Native GL rendering, audible mix, packaged ZIP and full room interaction remain S4 checks; unit tests do not establish those results. No push or merge was performed in S3.
