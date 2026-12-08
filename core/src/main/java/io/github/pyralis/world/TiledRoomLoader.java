package io.github.pyralis.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.loaders.FileHandleResolver;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TiledMapTile;
import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Loads the agreed finite TMX room schema and converts it to tile-sized world units. */
public final class TiledRoomLoader {
    private static final int DECOR_FIRST_GID = 25;
    private static final int DECOR_COLS = 8;

    private final Path assetsDirectory;

    public TiledRoomLoader(Path assetsDirectory) {
        this.assetsDirectory = Objects.requireNonNull(assetsDirectory, "assetsDirectory")
                .toAbsolutePath().normalize();
    }

    public TiledRoom load(String relativeMapPath) {
        return load(relativeMapPath, 1);
    }

    public TiledRoom load(String relativeMapPath, int chapterNumber) {
        Path mapPath = assetsDirectory.resolve(relativeMapPath).normalize();
        if (!mapPath.startsWith(assetsDirectory)) {
            throw new IllegalArgumentException("Map path must stay inside the assets directory.");
        }

        FileHandleResolver resolver = fileName -> {
            Path path = Path.of(fileName);
            Path resolved = path.isAbsolute() ? path : assetsDirectory.resolve(path);
            return Gdx.files.absolute(resolved.normalize().toString());
        };
        TmxMapLoader.Parameters parameters = new TmxMapLoader.Parameters();
        parameters.flipY = true;
        TiledMap map = new TmxMapLoader(resolver).load(mapPath.toString(), parameters);
        try {
            return buildRoom(map, chapterNumber);
        } catch (RuntimeException exception) {
            map.dispose();
            throw exception;
        }
    }

    private TiledRoom buildRoom(TiledMap map, int chapterNumber) {
        MapProperties properties = map.getProperties();
        if (!"orthogonal".equals(properties.get("orientation"))) {
            throw new IllegalArgumentException("Room maps must use orthogonal orientation.");
        }
        int width = requiredInteger(properties, "width");
        int height = requiredInteger(properties, "height");
        int tileWidth = requiredInteger(properties, "tilewidth");
        int tileHeight = requiredInteger(properties, "tileheight");
        if (width <= 0 || height <= 0 || tileWidth <= 0 || tileWidth != tileHeight) {
            throw new IllegalArgumentException("Room maps must be finite with square, positive tiles.");
        }

        TiledMapTileLayer ground = requiredTileLayer(map, "ground");
        TiledMapTileLayer walls = requiredTileLayer(map, "walls");
        TiledMapTileLayer decoration = requiredTileLayer(map, "decoration");
        requireLayerDimensions(ground, width, height, "ground");
        requireLayerDimensions(walls, width, height, "walls");
        requireLayerDimensions(decoration, width, height, "decoration");

        applyChapterDecorations(map, decoration, chapterNumber);

        float unitScale = 1f / tileWidth;
        WorldPoint playerSpawn = singleSpawn(map.getLayers().get("player_spawn"),
                "player_spawn", unitScale);
        WorldPoint portalSpawn = singleSpawn(map.getLayers().get("portal_spawn"),
                "portal_spawn", unitScale);
        Map<String, WorldPoint> enemySpawns = namedSpawns(
                map.getLayers().get("enemy_spawns"), unitScale);
        List<HazardZone> hazards = readHazards(
                map.getLayers().get("hazards"), unitScale);

        applyNearestFiltering(map);
        OrthogonalTiledMapRenderer renderer = new OrthogonalTiledMapRenderer(map, unitScale);
        return new TiledRoom(map, renderer, GridCollisionWorld.fromLayer(walls),
                width, height, playerSpawn, enemySpawns, portalSpawn, hazards);
    }

    private static void applyChapterDecorations(TiledMap map, TiledMapTileLayer decoration, int chapterNumber) {
        int rowOffset = Math.max(0, Math.min(2, chapterNumber - 1)) * DECOR_COLS;
        if (rowOffset == 0) {
            return;
        }
        for (int x = 0; x < decoration.getWidth(); x++) {
            for (int y = 0; y < decoration.getHeight(); y++) {
                TiledMapTileLayer.Cell cell = decoration.getCell(x, y);
                if (cell == null || cell.getTile() == null) {
                    continue;
                }
                int gid = cell.getTile().getId();
                if (gid >= DECOR_FIRST_GID && gid < DECOR_FIRST_GID + DECOR_COLS) {
                    TiledMapTile shifted = map.getTileSets().getTile(gid + rowOffset);
                    if (shifted != null) {
                        cell.setTile(shifted);
                    }
                }
            }
        }
    }

    private static TiledMapTileLayer requiredTileLayer(TiledMap map, String layerName) {
        MapLayer layer = map.getLayers().get(layerName);
        if (!(layer instanceof TiledMapTileLayer tileLayer)) {
            throw new IllegalArgumentException("TMX map must contain tile layer '" + layerName + "'.");
        }
        return tileLayer;
    }

    private static void requireLayerDimensions(TiledMapTileLayer layer, int width, int height,
                                               String layerName) {
        if (layer.getWidth() != width || layer.getHeight() != height) {
            throw new IllegalArgumentException("Layer '" + layerName + "' must match map dimensions.");
        }
    }

    private static WorldPoint singleSpawn(MapLayer layer, String layerName, float unitScale) {
        if (layer == null || layer.getObjects().getCount() != 1) {
            throw new IllegalArgumentException("Layer '" + layerName + "' must contain exactly one spawn.");
        }
        return pointFrom(layer.getObjects().get(0), unitScale);
    }

    private static Map<String, WorldPoint> namedSpawns(MapLayer layer, float unitScale) {
        if (layer == null || layer.getObjects().getCount() == 0) {
            throw new IllegalArgumentException("Layer 'enemy_spawns' must contain at least one spawn.");
        }
        Map<String, WorldPoint> spawns = new LinkedHashMap<>();
        for (int index = 0; index < layer.getObjects().getCount(); index++) {
            MapObject object = layer.getObjects().get(index);
            String name = object.getName();
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Every enemy spawn must have a unique object name.");
            }
            if (spawns.putIfAbsent(name, pointFrom(object, unitScale)) != null) {
                throw new IllegalArgumentException("Duplicate enemy spawn name: " + name);
            }
        }
        return spawns;
    }

    private static List<HazardZone> readHazards(MapLayer layer, float unitScale) {
        if (layer == null || layer.getObjects().getCount() == 0) {
            return List.of();
        }
        List<HazardZone> hazards = new ArrayList<>();
        for (int index = 0; index < layer.getObjects().getCount(); index++) {
            MapObject object = layer.getObjects().get(index);
            if (!(object instanceof RectangleMapObject rectangleObject)) {
                throw new IllegalArgumentException("Hazard objects must be rectangles.");
            }
            Rectangle rectangle = rectangleObject.getRectangle();
            if (rectangle.width <= 0f || rectangle.height <= 0f) {
                throw new IllegalArgumentException("Hazard rectangles must have positive dimensions.");
            }
            String name = object.getName();
            String id = (name == null || name.isBlank()) ? "hazard-" + (index + 1) : name;
            hazards.add(new HazardZone(
                    id,
                    rectangle.x * unitScale,
                    rectangle.y * unitScale,
                    rectangle.width * unitScale,
                    rectangle.height * unitScale
            ));
        }
        return List.copyOf(hazards);
    }

    private static WorldPoint pointFrom(MapObject object, float unitScale) {
        if (!(object instanceof RectangleMapObject rectangleObject)) {
            throw new IllegalArgumentException("Spawn objects must be rectangles with a center point.");
        }
        Rectangle rectangle = rectangleObject.getRectangle();
        if (rectangle.width <= 0f || rectangle.height <= 0f) {
            throw new IllegalArgumentException("Spawn rectangles must have positive dimensions.");
        }
        Vector2 center = rectangle.getCenter(new Vector2());
        return new WorldPoint(center.x * unitScale, center.y * unitScale);
    }

    private static int requiredInteger(MapProperties properties, String key) {
        Object value = properties.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        throw new IllegalArgumentException("TMX map is missing numeric property '" + key + "'.");
    }

    private static void applyNearestFiltering(TiledMap map) {
        for (MapLayer layer : map.getLayers()) {
            if (!(layer instanceof TiledMapTileLayer tileLayer)) {
                continue;
            }
            for (int x = 0; x < tileLayer.getWidth(); x++) {
                for (int y = 0; y < tileLayer.getHeight(); y++) {
                    TiledMapTileLayer.Cell cell = tileLayer.getCell(x, y);
                    if (cell != null && cell.getTile() != null
                            && cell.getTile().getTextureRegion() != null) {
                        Texture texture = cell.getTile().getTextureRegion().getTexture();
                        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
                    }
                }
            }
        }
    }
}