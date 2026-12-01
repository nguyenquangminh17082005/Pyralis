package io.github.pyralis.progression;

import java.util.List;
import java.util.Objects;

/**
 * D5 (Option 4x4 Trap): Dinh nghia hinh hoc va thong so chu ky cho bay mat dat co dinh 4x4 o (tile).
 * - Khong luu vao save.json (la trang thai runtime theo phien phong).
 * - Rang buoc an toan: khong de len player-start, portal, tuong vien hoac bay khac.
 */
public record HazardZone4x4(
    String id,
    String kind,
    int tileX,
    int tileY,
    float tileSize,
    float initialDelaySeconds,
    float idleSeconds,
    float telegraphSeconds,
    float activeSeconds,
    float hitIntervalSeconds,
    int damagePerTick,
    boolean affectsEnemies
) {
    public static final int FOOTPRINT_TILES = 4;
    public static final float DEFAULT_TILE_SIZE = 32f;

    public HazardZone4x4 {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Hazard id cannot be blank");
        }
        if (kind == null || kind.isBlank()) {
            throw new IllegalArgumentException("Hazard kind cannot be blank");
        }
        if (tileX < 0 || tileY < 0) {
            throw new IllegalArgumentException("Hazard tile coordinates must be non-negative");
        }
        if (tileSize <= 0f || !Float.isFinite(tileSize)) {
            throw new IllegalArgumentException("tileSize must be positive");
        }
        if (initialDelaySeconds < 0f || idleSeconds < 0f || telegraphSeconds <= 0f
            || activeSeconds <= 0f || hitIntervalSeconds <= 0f) {
            throw new IllegalArgumentException("Invalid hazard cycle timings");
        }
        if (damagePerTick <= 0) {
            throw new IllegalArgumentException("damagePerTick must be positive");
        }
    }

    public static HazardZone4x4 standard(
        String id,
        String kind,
        int tileX,
        int tileY,
        float initialDelaySeconds,
        int damagePerTick
    ) {
        return new HazardZone4x4(
            id,
            kind,
            tileX,
            tileY,
            DEFAULT_TILE_SIZE,
            initialDelaySeconds,
            2.5f,
            1.0f,
            1.5f,
            0.5f,
            damagePerTick,
            false
        );
    }

    public static HazardZone4x4 fromWorldTopLeft(
        String id,
        String kind,
        float worldX,
        float worldY,
        float tileSize,
        float initialDelaySeconds,
        int damagePerTick
    ) {
        int tx = Math.max(0, Math.round(worldX / tileSize));
        int ty = Math.max(0, Math.round(worldY / tileSize));
        return new HazardZone4x4(
            id,
            kind,
            tx,
            ty,
            tileSize,
            initialDelaySeconds,
            2.5f,
            1.0f,
            1.5f,
            0.5f,
            damagePerTick,
            false
        );
    }

    public int widthTiles() {
        return FOOTPRINT_TILES;
    }

    public int heightTiles() {
        return FOOTPRINT_TILES;
    }

    public float worldX() {
        return tileX * tileSize;
    }

    public float worldY() {
        return tileY * tileSize;
    }

    public float worldWidth() {
        return FOOTPRINT_TILES * tileSize;
    }

    public float worldHeight() {
        return FOOTPRINT_TILES * tileSize;
    }

    public boolean containsPoint(float x, float y) {
        return x >= worldX() && x <= worldX() + worldWidth()
            && y >= worldY() && y <= worldY() + worldHeight();
    }

    public boolean overlapsRect(float x, float y, float width, float height) {
        if (width < 0f || height < 0f) {
            return false;
        }
        return x < worldX() + worldWidth()
            && x + width > worldX()
            && y < worldY() + worldHeight()
            && y + height > worldY();
    }

    public boolean overlapsHazard(HazardZone4x4 other) {
        Objects.requireNonNull(other, "other cannot be null");
        return this.tileX < other.tileX + FOOTPRINT_TILES
            && this.tileX + FOOTPRINT_TILES > other.tileX
            && this.tileY < other.tileY + FOOTPRINT_TILES
            && this.tileY + FOOTPRINT_TILES > other.tileY;
    }

    public boolean overlapsSafeCircle(float centerX, float centerY, float radius) {
        float safeRadius = Math.max(0f, radius);
        float closestX = Math.max(worldX(), Math.min(centerX, worldX() + worldWidth()));
        float closestY = Math.max(worldY(), Math.min(centerY, worldY() + worldHeight()));
        float dx = centerX - closestX;
        float dy = centerY - closestY;
        return (dx * dx + dy * dy) < (safeRadius * safeRadius);
    }

    /**
     * Kiem tra bo tri danh sach bay 4x4 trong map (loai tru tuong vien 1 o, khong de spawn/portal, khong chong nhau).
     */
    public static void validateLayout(
        List<HazardZone4x4> zones,
        int mapWidthTiles,
        int mapHeightTiles,
        float playerSpawnX,
        float playerSpawnY,
        float portalSpawnX,
        float portalSpawnY,
        float safeRadiusWorld
    ) {
        Objects.requireNonNull(zones, "zones cannot be null");
        for (int i = 0; i < zones.size(); i++) {
            HazardZone4x4 z = Objects.requireNonNull(zones.get(i), "hazard zone cannot be null");
            if (z.tileX() < 1 || z.tileY() < 1
                || z.tileX() + FOOTPRINT_TILES > mapWidthTiles - 1
                || z.tileY() + FOOTPRINT_TILES > mapHeightTiles - 1) {
                throw new IllegalArgumentException("Hazard 4x4 '" + z.id() + "' exceeds playable map bounds");
            }
            if (z.overlapsSafeCircle(playerSpawnX, playerSpawnY, safeRadiusWorld)) {
                throw new IllegalArgumentException("Hazard 4x4 '" + z.id() + "' overlaps player-start safe zone");
            }
            if (z.overlapsSafeCircle(portalSpawnX, portalSpawnY, safeRadiusWorld)) {
                throw new IllegalArgumentException("Hazard 4x4 '" + z.id() + "' overlaps portal safe zone");
            }
            for (int j = i + 1; j < zones.size(); j++) {
                HazardZone4x4 other = zones.get(j);
                if (z.id().equals(other.id())) {
                    throw new IllegalArgumentException("Duplicate hazard id: " + z.id());
                }
                if (z.overlapsHazard(other)) {
                    throw new IllegalArgumentException(
                        "Hazard 4x4 '" + z.id() + "' overlaps '" + other.id() + "'");
                }
            }
        }
    }
}
