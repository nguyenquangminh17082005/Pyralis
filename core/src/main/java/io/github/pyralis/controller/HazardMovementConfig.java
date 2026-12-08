package io.github.pyralis.controller;

import com.badlogic.gdx.math.Rectangle;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.HazardZone;

/** World units, never texture pixels. Bounds contain the entire moving footprint. */
public record HazardMovementConfig(float minX, float minY, float maxX, float maxY,
                                   float speed, float retractDuration) {
    public static final float SPIKE_RETRACT_SECONDS = .15f;
    public HazardMovementConfig {
        if (!Float.isFinite(minX) || !Float.isFinite(minY) || !Float.isFinite(maxX)
                || !Float.isFinite(maxY) || maxX <= minX || maxY <= minY
                || !Float.isFinite(speed) || speed <= 0
                || !Float.isFinite(retractDuration) || retractDuration < 0) {
            throw new IllegalArgumentException("Invalid hazard movement configuration");
        }
    }

    public static HazardMovementConfig chapter2Room2() {
        return new HazardMovementConfig(9, 6, 23, 14, 1, SPIKE_RETRACT_SECONDS);
    }

    public void validate(HazardZone initial, CollisionWorld collision) {
        if (initial.x() < minX || initial.y() < minY
                || initial.x() + initial.width() > maxX || initial.y() + initial.height() > maxY
                || collision.isBlocked(new Rectangle(minX, minY, maxX - minX, maxY - minY))) {
            throw new IllegalArgumentException("Hazard movement area must be clear and contain initial zone");
        }
        // Validate the one-tile escape corridor around this room's movement area too.
        if (collision.isBlocked(new Rectangle(minX - 1, minY - 1, maxX - minX + 2, maxY - minY + 2))) {
            throw new IllegalArgumentException("Hazard movement area requires a clear one-tile escape margin");
        }
    }
}
