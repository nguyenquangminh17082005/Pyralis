package io.github.pyralis.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import java.util.Optional;

/** Collision boundary shared by movement and later skillshot/projectile code. */
public interface CollisionWorld {
    boolean isBlocked(Rectangle hitbox);

    /** Returns the displacement that can be applied, resolving X then Y so the body slides. */
    Vector2 resolveMovement(Rectangle hitbox, Vector2 requestedDelta);

    Optional<RaycastHit> castSegment(Vector2 start, Vector2 end, float radius);
}
