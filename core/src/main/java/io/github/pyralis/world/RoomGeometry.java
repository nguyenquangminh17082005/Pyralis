package io.github.pyralis.world;

import java.util.Map;

/** Read-only scene geometry supplied by the TMX loader to the room session. */
public record RoomGeometry(CollisionWorld collision, WorldPoint playerSpawn,
                           Map<String, WorldPoint> enemySpawns, WorldPoint portalSpawn) {
    public RoomGeometry { enemySpawns = Map.copyOf(enemySpawns); }
}
