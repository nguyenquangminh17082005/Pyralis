package io.github.pyralis.movement;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.world.CollisionWorld;
import java.util.Objects;

/** Applies normalized movement intent to a hitbox while leaving player stats and identity to B. */
public final class PlayerMovement {
    private final CollisionWorld collisionWorld;

    public PlayerMovement(CollisionWorld collisionWorld) {
        this.collisionWorld = Objects.requireNonNull(collisionWorld, "collisionWorld");
    }

    public Rectangle move(Rectangle hitbox, Vector2 direction, float speed, float deltaSeconds) {
        Objects.requireNonNull(hitbox, "hitbox");
        Objects.requireNonNull(direction, "direction");
        if (speed <= 0f || deltaSeconds <= 0f || direction.isZero()) {
            return new Rectangle(hitbox);
        }
        Vector2 displacement = new Vector2(direction).nor().scl(speed * deltaSeconds);
        Vector2 resolved = collisionWorld.resolveMovement(hitbox, displacement);
        return new Rectangle(hitbox.x + resolved.x, hitbox.y + resolved.y,
                hitbox.width, hitbox.height);
    }
}
