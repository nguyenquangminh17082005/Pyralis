package io.github.pyralis.world;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Owns a loaded room map, its renderer, collision grid and authored spawn points. */
public final class TiledRoom implements AutoCloseable {
    private final TiledMap map;
    private final OrthogonalTiledMapRenderer renderer;
    private final CollisionWorld collisionWorld;
    private final int widthTiles;
    private final int heightTiles;
    private final WorldPoint playerSpawn;
    private final Map<String, WorldPoint> enemySpawns;
    private final WorldPoint portalSpawn;
    private final List<HazardZone> hazards;

    TiledRoom(TiledMap map, OrthogonalTiledMapRenderer renderer, CollisionWorld collisionWorld,
              int widthTiles, int heightTiles, WorldPoint playerSpawn,
              Map<String, WorldPoint> enemySpawns, WorldPoint portalSpawn) {
        this(map, renderer, collisionWorld, widthTiles, heightTiles,
                playerSpawn, enemySpawns, portalSpawn, List.of());
    }

    TiledRoom(TiledMap map, OrthogonalTiledMapRenderer renderer, CollisionWorld collisionWorld,
              int widthTiles, int heightTiles, WorldPoint playerSpawn,
              Map<String, WorldPoint> enemySpawns, WorldPoint portalSpawn,
              List<HazardZone> hazards) {
        this.map = Objects.requireNonNull(map, "map");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.collisionWorld = Objects.requireNonNull(collisionWorld, "collisionWorld");
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
        this.playerSpawn = Objects.requireNonNull(playerSpawn, "playerSpawn");
        this.enemySpawns = Map.copyOf(enemySpawns);
        this.portalSpawn = Objects.requireNonNull(portalSpawn, "portalSpawn");
        this.hazards = hazards == null ? List.of() : List.copyOf(hazards);
    }

    public void render(OrthographicCamera camera) {
        renderer.setView(camera);
        renderer.render();
    }

    public CollisionWorld collisionWorld() {
        return collisionWorld;
    }

    public RoomGeometry geometry() {
        return new RoomGeometry(collisionWorld, playerSpawn, enemySpawns, portalSpawn, hazards);
    }

    public int widthTiles() {
        return widthTiles;
    }

    public int heightTiles() {
        return heightTiles;
    }

    public WorldPoint playerSpawn() {
        return playerSpawn;
    }

    public Map<String, WorldPoint> enemySpawns() {
        return enemySpawns;
    }

    public WorldPoint portalSpawn() {
        return portalSpawn;
    }

    public List<HazardZone> hazards() {
        return hazards;
    }

    @Override
    public void close() {
        renderer.dispose();
        map.dispose();
    }
}