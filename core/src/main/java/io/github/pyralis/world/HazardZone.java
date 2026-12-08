package io.github.pyralis.world;

import com.badlogic.gdx.math.Rectangle;
import java.util.Objects;

/** Vùng nguy hiểm môi trường (Phase 5 - A5.1). Dùng chung cho A, B, C, E. */
public record HazardZone(String id, float x, float y, float width, float height) {
    public HazardZone {
        Objects.requireNonNull(id, "id cannot be null");
        if (id.isBlank()) throw new IllegalArgumentException("Hazard id cannot be blank");
        if (!Float.isFinite(x) || !Float.isFinite(y)
                || !Float.isFinite(width) || !Float.isFinite(height)
                || width <= 0f || height <= 0f) {
            throw new IllegalArgumentException("Invalid hazard bounds");
        }
    }

    public Rectangle bounds() {
        return new Rectangle(x, y, width, height);
    }

    public boolean contains(float worldX, float worldY) {
        return worldX >= x && worldX <= x + width && worldY >= y && worldY <= y + height;
    }
}