# Member A implementation checklist

Scope follows SPEC_PYRALIS.md sections 10, 12, 13.2, 13.4, 14 and 17.1–17.4. This checklist covers A's owned work; combat, AI, campaign state and UI remain with B–E.

## A1. Project and desktop build — B01

- [x] Create Gradle multi-project layout with core and lwjgl3 modules.
- [x] Pin libGDX 1.14.2 and Java release 21; add JUnit Jupiter.
- [x] Add the generated Gradle Wrapper pinned to 9.5.0.
- [ ] Verify the three standard commands on a second machine.
- [x] Build and smoke-test a runnable desktop distribution outside the IDE on this machine.

Done when another member can clone the repository, run the desktop app, run core tests, and build without a globally installed Gradle.

## A2. Input boundary and movement — B03

- [x] Add a framework-neutral InputFrame for normalized WASD input and discrete pointer presses.
- [x] Adapt WASD, left/right clicks, and discrete gameplay commands into the frame.
- [x] Implement hitbox movement with X/Y wall sliding and no diagonal speed bonus.
- [ ] Confirm the proposed Q skill key with the group; its binding is centralized and easy to change.

Done when controllers can consume movement and click intents without calling Gdx.input, and the player cannot move through a wall.

## A3. Camera and coordinate conversion — B03

- [x] Use OrthographicCamera with FitViewport(20, 11.25).
- [x] Follow the player, center on maps smaller than the viewport, and clamp to larger map bounds.
- [x] Update the viewport on resize and convert screen pointer coordinates after camera movement.

Done when resizing keeps pointer world coordinates aligned with rendered targets.

## A4. Tiled room loading and collision — B03

- [x] Load finite orthogonal TMX maps and render at one world unit per tile.
- [x] Require ground, walls, decoration, player_spawn, enemy_spawns and portal_spawn layers.
- [x] Build collision from walls only; keep decoration out of gameplay collision.
- [x] Provide a placeholder room and stable spawn-point data for C and D.
- [x] Expose segment raycast with a collision radius for later skillshot/projectile use.
- [ ] Verify a Tiled-authored room with the group before replacing the placeholder.

Done when the desktop test room loads, draws, resolves wall movement and reports the first wall hit along a ray.

## A5. Integration, packaging and handoff

- [x] Document module ownership and the contracts consumed by B–E.
- [x] Run core tests and the desktop build; fix any integration failures.
- [x] Build and run the packaged distribution from the command line on this machine.
- [x] Add map authoring and packaging notes to the team documentation.
- [ ] Verify the build and packaged distribution on a second machine.

Expected handoff API: InputFrame, GameAction, CollisionWorld, RaycastHit, PlayerMovement, CameraRig and TiledRoomLoader/TiledRoom. A owns input adaptation, camera, map loading/rendering and collision; B owns player/combat decisions, C owns enemy behavior, D owns room progression, and E owns screens/HUD.
