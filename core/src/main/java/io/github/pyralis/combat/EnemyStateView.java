package io.github.pyralis.combat;

/** Immutable presentation state. Animation and warning shapes never apply damage. */
public record EnemyStateView(long entityId, String state, boolean phase2, String pattern,
                             String animation, float animationTime, float progress,
                             float facingDegrees, Telegraph telegraph) {
    public record Telegraph(Shape shape, float x, float y, float degrees, float range, float cone, int rays, float radius) {}
    public enum Shape { CIRCLE, LINE, CONE, FAN, RING }
}
