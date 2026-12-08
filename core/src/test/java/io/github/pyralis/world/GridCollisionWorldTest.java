package io.github.pyralis.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GridCollisionWorldTest {
    @Test
    void movementStopsAtWallAndSlidesAlongIt() {
        GridCollisionWorld world = worldWithWall(8, 8, 3, 2);
        Rectangle hitbox = new Rectangle(1f, 2.2f, 0.6f, 0.6f);

        Vector2 moved = world.resolveMovement(hitbox, new Vector2(4f, 1f));

        assertEquals(1.4f, moved.x, 0.0001f);
        assertEquals(1f, moved.y, 0.0001f);
        assertFalse(world.isBlocked(new Rectangle(
                hitbox.x + moved.x, hitbox.y + moved.y, hitbox.width, hitbox.height)));
    }

    @Test
    void mapEdgesBlockMovement() {
        GridCollisionWorld world = new GridCollisionWorld(5, 5, new boolean[5][5]);
        Rectangle hitbox = new Rectangle(0.2f, 1f, 0.6f, 0.6f);

        Vector2 moved = world.resolveMovement(hitbox, new Vector2(-1f, 0f));

        assertEquals(-0.2f, moved.x, 0.0001f);
        assertFalse(world.isBlocked(new Rectangle(
                hitbox.x + moved.x, hitbox.y, hitbox.width, hitbox.height)));
    }

    @Test
    void raycastReturnsNearestWallAndExpandsItByRadius() {
        GridCollisionWorld world = worldWithWall(8, 5, 3, 2);

        Optional<RaycastHit> pointRay = world.castSegment(
                new Vector2(1f, 2.5f), new Vector2(7f, 2.5f), 0f);
        Optional<RaycastHit> wideRay = world.castSegment(
                new Vector2(1f, 2.5f), new Vector2(7f, 2.5f), 0.5f);
        Optional<RaycastHit> clearRay = world.castSegment(
                new Vector2(1f, 4.5f), new Vector2(7f, 4.5f), 0f);

        assertTrue(pointRay.isPresent());
        assertEquals(3f, pointRay.orElseThrow().x(), 0.0001f);
        assertEquals(1f / 3f, pointRay.orElseThrow().fraction(), 0.0001f);
        assertEquals(2.5f, wideRay.orElseThrow().x(), 0.0001f);
        assertTrue(clearRay.isEmpty());
    }

    private static GridCollisionWorld worldWithWall(int width, int height, int wallX, int wallY) {
        boolean[][] cells = new boolean[width][height];
        cells[wallX][wallY] = true;
        return new GridCollisionWorld(width, height, cells);
    }
}
