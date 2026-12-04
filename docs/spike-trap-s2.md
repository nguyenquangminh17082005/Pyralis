# Spike trap S2 — combat, lifecycle and walking escape

Verified 2026-12-04 on `codex/spike-trap-animation`, following S1 commit `ab42dd7`. PR #34 remains outside this branch.

## Result

The S1 runtime already publishes moving bounds to the shared combat pipeline and closes/freezes through RoomPlaySession. S2 adds regression coverage; no production logic, balance, loot, save schema or asset changes were necessary.

`./gradlew.bat -g ../.gradle-p2-a :core:test`: **180 tests, 0 failures, 0 errors, 0 skipped** (173 existing + 7 new test methods).

## Evidence

`SpikeTrapCombatLifecycleTest` verifies:

1. An actually moved trap leaves its old footprint safe and hits at its new position, for both classes. Raw 14 MAGICAL produces 13 HP damage to the starter fighter and 12 to the starter mage, with environmental source and no crit. Leaving/reentering the same ACTIVE does not repeat; the next cycle can hit again. WAITING, WARNING and RECOVERING cause no damage.
2. A real dash iframe blocks the activation. Staying inside after iframe expiration does not retry the same blocked attempt.
3. Hurt protection from a preceding accepted hit also blocks the trap activation; the following cycle can hit again.
4. Both classes walk out from the center of the locked footprint without Dash using their entire 0.6x0.6 hitbox. The matrix covers four directions at four reached movement limits plus a central position (40 combinations). Positions are driven to limits by movement before testing; collision checks prove the player remains in free space and HP is unchanged through ACTIVE.
5. RoomPlaySession's shared overlay gate freezes snapshots (position, phase/progress/cycle), simulation time, HP and transition callbacks in all four phases. Clearing during each phase closes the hazard, prepares the portal and pays only eight mobs plus the room bonus (74 gold / 8 Soul); advancing time afterward produces no extra damage, cue or reward.
6. A lethal trap hit on the same tick as the last mob deaths produces FAILED, no portal and no rewards. Retry restores the chapter-entry checkpoint c2_r1 with full HP. The disposed old room remains frozen; a fresh c2_r2 starts at the authored origin with cycle zero.
7. Other C2 normal rooms and the C2 boss ignore authored hazard geometry.

Combat tests use the actual HazardCycleController and RoomCombatRuntime with a deterministic random source (including zero to catch accidental crit). Lifecycle/walking tests use RoomPlaySession, current catalog spawns and RoomTemplates collision walls with an injected authored 4x4 trap; enemy AI is omitted to isolate trap outcomes. The existing TMX/template parity and S1 real-TMX movement tests also pass in the full suite.

## Limits and next step

These are automated simulation checks, not native desktop or human balance acceptance. Overlay tests exercise the common gameplayBlocked gate used by pause/shop/story; they do not click every UI. Cue checks observe transition callbacks, not audible playback. Frozen snapshots provide the animation clock contract; sprite-frame behavior is implemented and checked in S3.

S3 creates the spike spritesheet and metal activation sound, and connects rendering/audio to these snapshots. S4 packages the ZIP and performs native testing on the real loaded map with isolated save data. No push, PR creation or merge was performed in S2.
