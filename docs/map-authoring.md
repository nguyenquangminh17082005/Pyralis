# Pyralis room map authoring

The desktop prototype loads finite orthogonal TMX maps through `TiledRoomLoader`. Use square tiles; each tile is rendered as one world unit regardless of its pixel dimensions. The placeholder is `assets/maps/test-room.tmx`.

Confirmed design, 12 November 2026 (SPEC v1.0): 32x32 source tiles, one-tile-thick walls, main corridors at least two tiles wide. Two ordinary-room templates use the paired-L and four-short-bars references in `art/source/rooms/`. Boss rooms have a closed outer boundary and no blocking interior walls. Room sizes 32x20 / 36x24 remain trial values. Maps/tileset for these references are planned, not yet authored in this documentation update.

## Required layers

Create these layers with the exact names and types:

| Layer | Tiled layer type | Purpose |
| --- | --- | --- |
| `ground` | Tile layer | Floor and other walkable ground visuals |
| `walls` | Tile layer | Solid cells used for player movement and raycast collision |
| `decoration` | Tile layer | Visual detail; does not block movement or raycasts |
| `player_spawn` | Object layer | Exactly one rectangle object; its center is the spawn point |
| `enemy_spawns` | Object layer | One or more rectangle objects with unique, non-empty names |
| `portal_spawn` | Object layer | Exactly one rectangle object; its center is the portal point |

All tile layers must have the same width and height as the map. Spawn rectangles need positive width and height; only their center is used. Use unique names such as `mob-01`, `mob-02`, or `boss-01` so campaign and enemy systems can refer to stable spawn IDs.

## Coordinate and collision rules

- Use a finite, orthogonal map with positive dimensions and square tiles.
- Draw blocking cells on `walls`; empty cells on that layer remain walkable.
- Keep visual-only details on `decoration`, not `walls`.
- Put spawn rectangles over walkable floor and inside the map. The loader converts their centers to world coordinates, with one world unit per tile.
- Pixel art textures are switched to nearest-neighbor filtering when the map loads.
- Validate connectivity between player/enemy spawns and the portal, using the same walls data as collision/pathfinding. Do not use sprite extents as hitboxes: trial player/mob hitboxes are 0.6x0.6 tiles and boss hitboxes 1.2x1.2 tiles.
- Keep the existing layer names when replacing the placeholder so C, D, and the desktop screen can consume the same map contract.

The loader validates layer types, dimensions, and spawn object shape. RoomPlaySession additionally rejects blocked player/enemy spawns; E2 tests validate paths from player to every spawn/portal and a 1.8-tile primary route.

## E2 authored rooms

`tools/build-room-assets.ps1` regenerates the original 32px tile sheet, Soul icon and three maps from RoomTemplates. The normal rooms are32×20 and boss36×24 trial dimensions. `RoomCatalog` maps c1_r1…c3_r4 to these templates and C's spawn compositions. See `docs/e2-presentation.md` for scope, native screenshots and pending combat/AI API wiring.

## Desktop package

From the repository root, run `./gradlew :lwjgl3:distZip` (Windows: `gradlew.bat :lwjgl3:distZip`). Extract the archive under `lwjgl3/build/distributions` and launch `bin/pyralis.bat` on Windows. The package includes `assets`; a JDK/JRE 21 or newer must be available on `PATH`.
