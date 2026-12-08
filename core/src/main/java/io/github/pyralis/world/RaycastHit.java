package io.github.pyralis.world;

/** First wall hit along a segment. Fraction is in the inclusive range [0, 1]. */
public record RaycastHit(float x, float y, float fraction) {
}
