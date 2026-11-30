package io.github.pyralis.world;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record RoomGeometry(
        CollisionWorld collision,
        WorldPoint playerSpawn,
        Map<String, WorldPoint> enemySpawns,
        WorldPoint portalSpawn,
        List<HazardZone> hazards
) {
    public RoomGeometry {
        Objects.requireNonNull(collision, "collision");
        Objects.requireNonNull(playerSpawn, "playerSpawn");
        Objects.requireNonNull(enemySpawns, "enemySpawns");
        Objects.requireNonNull(portalSpawn, "portalSpawn");
        enemySpawns = Map.copyOf(enemySpawns);
        hazards = hazards == null ? List.of() : List.copyOf(hazards);
    }

    public RoomGeometry(
            CollisionWorld collision,
            WorldPoint playerSpawn,
            Map<String, WorldPoint> enemySpawns,
            WorldPoint portalSpawn
    ) {
        this(collision, playerSpawn, enemySpawns, portalSpawn, List.of());
    }
}