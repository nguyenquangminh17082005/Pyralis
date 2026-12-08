package io.github.pyralis.combat;

/** Uses hit timestamps, so simultaneous hits consume one 0.25-second hurt window. */
final class PlayerProtection {
    private float hurtUntil;
    boolean protects(float timestamp) { return timestamp + .000001f < hurtUntil; }
    void onHit(float timestamp) { hurtUntil = timestamp + .25f; }
    float remaining(float time) { return Math.max(0, hurtUntil - time); }
    void restore(float remaining) { hurtUntil = remaining; }
}
