package io.github.pyralis.combat;

import io.github.pyralis.world.WorldPoint;

/** Presentation-only geometry; consuming it must never cast or apply damage. */
public record SkillPreviewSnapshot(Shape shape, WorldPoint origin, WorldPoint end,
                                   float directionDegrees, float range, float radius,
                                   float coneDegrees, boolean blocked) {
    public enum Shape { CONE, LINE }
}
