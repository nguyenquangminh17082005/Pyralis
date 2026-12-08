package io.github.pyralis.world;

import com.badlogic.gdx.maps.tiled.TiledMapTileLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.Objects;
import java.util.Optional;

/** Tile-grid collision geometry. A solid cell blocks the whole tile square. */
public final class GridCollisionWorld implements CollisionWorld {
    private static final float EPSILON = 0.00001f;

    private final int width;
    private final int height;
    private final boolean[] solid;

    public GridCollisionWorld(int width, int height, boolean[][] solidCells) {
        if (width <= 0 || height <= 0 || solidCells.length != width) {
            throw new IllegalArgumentException("Grid dimensions must be positive and match the columns.");
        }
        this.width = width;
        this.height = height;
        this.solid = new boolean[width * height];
        for (int x = 0; x < width; x++) {
            if (solidCells[x] == null || solidCells[x].length != height) {
                throw new IllegalArgumentException("Every grid column must match the height.");
            }
            for (int y = 0; y < height; y++) {
                solid[index(x, y)] = solidCells[x][y];
            }
        }
    }

    public static GridCollisionWorld fromLayer(TiledMapTileLayer walls) {
        Objects.requireNonNull(walls, "walls");
        int width = walls.getWidth();
        int height = walls.getHeight();
        boolean[][] cells = new boolean[width][height];
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                cells[x][y] = walls.getCell(x, y) != null
                        && walls.getCell(x, y).getTile() != null;
            }
        }
        return new GridCollisionWorld(width, height, cells);
    }

    @Override
    public boolean isBlocked(Rectangle hitbox) {
        if (hitbox.width <= 0f || hitbox.height <= 0f) {
            return true;
        }
        if (hitbox.x < 0f || hitbox.y < 0f
                || hitbox.x + hitbox.width > width + EPSILON
                || hitbox.y + hitbox.height > height + EPSILON) {
            return true;
        }

        int minX = floor(hitbox.x + EPSILON);
        int maxX = floor(hitbox.x + hitbox.width - EPSILON);
        int minY = floor(hitbox.y + EPSILON);
        int maxY = floor(hitbox.y + hitbox.height - EPSILON);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                if (isSolid(x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public Vector2 resolveMovement(Rectangle hitbox, Vector2 requestedDelta) {
        Objects.requireNonNull(hitbox, "hitbox");
        Objects.requireNonNull(requestedDelta, "requestedDelta");
        if (isBlocked(hitbox)) {
            return new Vector2();
        }

        Rectangle moved = new Rectangle(hitbox);
        float moveX = moveAlongX(moved, requestedDelta.x);
        moved.x += moveX;
        float moveY = moveAlongY(moved, requestedDelta.y);
        return new Vector2(moveX, moveY);
    }

    @Override
    public Optional<RaycastHit> castSegment(Vector2 start, Vector2 end, float radius) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (radius < 0f) {
            throw new IllegalArgumentException("Raycast radius cannot be negative.");
        }

        float dx = end.x - start.x;
        float dy = end.y - start.y;
        float nearestFraction = Float.POSITIVE_INFINITY;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (!isSolid(x, y)) {
                    continue;
                }
                float fraction = intersectionFraction(
                        start.x, start.y, dx, dy,
                        x - radius, x + 1f + radius,
                        y - radius, y + 1f + radius);
                if (fraction >= 0f && fraction < nearestFraction) {
                    nearestFraction = fraction;
                }
            }
        }
        if (!Float.isFinite(nearestFraction)) {
            return Optional.empty();
        }
        return Optional.of(new RaycastHit(
                start.x + dx * nearestFraction,
                start.y + dy * nearestFraction,
                nearestFraction));
    }

    private float moveAlongX(Rectangle bounds, float distance) {
        if (distance == 0f) {
            return 0f;
        }
        float allowed = distance > 0f
                ? Math.min(distance, Math.max(0f, width - bounds.x - bounds.width))
                : Math.max(distance, -bounds.x);
        int minX = Math.max(0, floor(Math.min(bounds.x, bounds.x + distance)));
        int maxX = Math.min(width - 1, floor(Math.max(bounds.x + bounds.width,
                bounds.x + distance + bounds.width) - EPSILON));
        int minY = Math.max(0, floor(bounds.y + EPSILON));
        int maxY = Math.min(height - 1, floor(bounds.y + bounds.height - EPSILON));

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                if (!isSolid(x, y)) {
                    continue;
                }
                if (distance > 0f) {
                    float gap = x - (bounds.x + bounds.width);
                    if (gap >= -EPSILON && gap <= distance + EPSILON) {
                        allowed = Math.min(allowed, Math.max(0f, gap));
                    }
                } else {
                    float gap = bounds.x - (x + 1f);
                    if (gap >= -EPSILON && gap <= -distance + EPSILON) {
                        allowed = Math.max(allowed, -Math.max(0f, gap));
                    }
                }
            }
        }
        return allowed;
    }

    private float moveAlongY(Rectangle bounds, float distance) {
        if (distance == 0f) {
            return 0f;
        }
        float allowed = distance > 0f
                ? Math.min(distance, Math.max(0f, height - bounds.y - bounds.height))
                : Math.max(distance, -bounds.y);
        int minX = Math.max(0, floor(bounds.x + EPSILON));
        int maxX = Math.min(width - 1, floor(bounds.x + bounds.width - EPSILON));
        int minY = Math.max(0, floor(Math.min(bounds.y, bounds.y + distance)));
        int maxY = Math.min(height - 1, floor(Math.max(bounds.y + bounds.height,
                bounds.y + distance + bounds.height) - EPSILON));

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                if (!isSolid(x, y)) {
                    continue;
                }
                if (distance > 0f) {
                    float gap = y - (bounds.y + bounds.height);
                    if (gap >= -EPSILON && gap <= distance + EPSILON) {
                        allowed = Math.min(allowed, Math.max(0f, gap));
                    }
                } else {
                    float gap = bounds.y - (y + 1f);
                    if (gap >= -EPSILON && gap <= -distance + EPSILON) {
                        allowed = Math.max(allowed, -Math.max(0f, gap));
                    }
                }
            }
        }
        return allowed;
    }

    private boolean isSolid(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height || solid[index(x, y)];
    }

    private int index(int x, int y) {
        return x * height + y;
    }

    private static int floor(float value) {
        return (int) Math.floor(value);
    }

    private static float intersectionFraction(float startX, float startY, float dx, float dy,
                                               float minX, float maxX, float minY, float maxY) {
        float[] xRange = segmentRange(startX, dx, minX, maxX);
        if (xRange == null) {
            return -1f;
        }
        float[] yRange = segmentRange(startY, dy, minY, maxY);
        if (yRange == null) {
            return -1f;
        }
        float entry = Math.max(xRange[0], yRange[0]);
        float exit = Math.min(xRange[1], yRange[1]);
        if (entry > exit || exit < 0f || entry > 1f) {
            return -1f;
        }
        return Math.max(0f, entry);
    }

    private static float[] segmentRange(float start, float delta, float min, float max) {
        if (Math.abs(delta) < EPSILON) {
            return start < min || start > max ? null : new float[]{Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY};
        }
        float first = (min - start) / delta;
        float second = (max - start) / delta;
        return first <= second ? new float[]{first, second} : new float[]{second, first};
    }
}
