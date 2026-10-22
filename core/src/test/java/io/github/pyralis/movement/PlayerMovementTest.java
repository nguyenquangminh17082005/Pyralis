package io.github.pyralis.movement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.world.GridCollisionWorld;
import org.junit.jupiter.api.Test;

class PlayerMovementTest {
    @Test
    void diagonalMovementDoesNotIncreaseSpeed() {
        PlayerMovement movement = new PlayerMovement(
                new GridCollisionWorld(10, 10, new boolean[10][10]));

        Rectangle result = movement.move(
                new Rectangle(2f, 2f, 0.6f, 0.6f), new Vector2(1f, 1f), 4f, 1f);

        float expected = (float) (4f / Math.sqrt(2f));
        assertEquals(2f + expected, result.x, 0.0001f);
        assertEquals(2f + expected, result.y, 0.0001f);
    }

    @Test
    void nonPositiveSpeedOrDeltaDoesNotMoveTheHitbox() {
        PlayerMovement movement = new PlayerMovement(
                new GridCollisionWorld(10, 10, new boolean[10][10]));
        Rectangle start = new Rectangle(2f, 2f, 0.6f, 0.6f);

        Rectangle noSpeed = movement.move(start, new Vector2(1f, 0f), 0f, 1f);
        Rectangle noTime = movement.move(start, new Vector2(1f, 0f), 4f, 0f);

        assertEquals(start.x, noSpeed.x, 0f);
        assertEquals(start.y, noSpeed.y, 0f);
        assertEquals(start.x, noTime.x, 0f);
        assertEquals(start.y, noTime.y, 0f);
    }
}
