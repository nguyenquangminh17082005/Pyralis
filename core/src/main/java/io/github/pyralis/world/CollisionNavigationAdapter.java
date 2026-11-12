package io.github.pyralis.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.Objects;

/** Adapts C's pathfinding API to A's authoritative collision and raycast world. */
public final class CollisionNavigationAdapter implements NavigationMap {
    private final CollisionWorld collisionWorld;
    private final int widthInTiles;
    private final int heightInTiles;

    public CollisionNavigationAdapter(CollisionWorld collisionWorld, int widthInTiles, int heightInTiles) {
        this.collisionWorld = Objects.requireNonNull(collisionWorld, "collisionWorld");
        if (widthInTiles <= 0 || heightInTiles <= 0) {
            throw new IllegalArgumentException("Room dimensions must be positive.");
        }
        this.widthInTiles = widthInTiles;
        this.heightInTiles = heightInTiles;
    }

    @Override
    public int getWidthInTiles() {
        return widthInTiles;
    }

    @Override
    public int getHeightInTiles() {
        return heightInTiles;
    }

    @Override
    public boolean isTileBlocked(int tileX, int tileY) {
        if (tileX < 0 || tileY < 0 || tileX >= widthInTiles || tileY >= heightInTiles) {
            return true;
        }
        return collisionWorld.isBlocked(new Rectangle(tileX, tileY, 1f, 1f));
    }

    @Override
    public boolean canFitAt(float centerX, float centerY, float hitboxSize) {
        if (hitboxSize <= 0f) {
            return false;
        }
        float half = hitboxSize / 2f;
        return !collisionWorld.isBlocked(
                new Rectangle(centerX - half, centerY - half, hitboxSize, hitboxSize));
    }

    @Override
    public boolean hasLineOfSight(Vector2 start, Vector2 end, float projectileRadius) {
        return collisionWorld.castSegment(start, end, projectileRadius).isEmpty();
    }
}
