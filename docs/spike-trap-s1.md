# Spike trap S1 — movement

Implemented 2026-12-04 on `codex/spike-trap-animation`, based on test-sync commit `d75b4c2` and integration `c633ddd`. Remote integration was fetched and still points at `c633ddd`. PR #34 is not included.

## Behavior

- Only the existing c2_r2 hazard opts into movement through RoomPlaySession.
- Footprint remains 4x4 world tiles. Speed is 1 tile/s; lower-left coordinates are constrained to x=9..19, y=6..10. The movement area plus its one-tile escape margin is validated against the collision map at connection time.
- Target is the player's current position, clamped so the full footprint stays in the center area. Movement normalizes diagonal speed and stops at the target. Collision uses the existing swept full-footprint resolver.
- WAITING moves; WARNING and ACTIVE lock position. RECOVERING holds for the first .15 seconds, then moves. Phase-crossing deltas spend movement time only in eligible portions.
- Snapshots and transition callbacks publish the current immutable HazardZone. Initial coordinates are retained separately and restored by reset.
- Pause/close stop movement through the existing lifecycle. No new pathfinding, entity, loot, save fields or damage system.

## Verification

`./gradlew.bat -g ../.gradle-p2-a :core:test`: **173 tests, 0 failures, 0 errors**.

Five new controller tests exercise normalized speed, direction changes, no overshoot, phase boundaries/retraction, large vs fixed steps, clamping, pause/close/reset, footprint and escape-margin validation. The existing TMX layout test now also validates the movement area and constructs a real RoomPlaySession with parsed TMX geometry and hazards, proving runtime movement and pause wiring (AI omitted in this fixture).

Native desktop playtest and ZIP packaging are scheduled for S4; they were not performed for S1. Current visuals remain the existing colored zone until S3. S2 will verify combat hits at moved coordinates, lifecycle and walking escape with the full player hitbox.
