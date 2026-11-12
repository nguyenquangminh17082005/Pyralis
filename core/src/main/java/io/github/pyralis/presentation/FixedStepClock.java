package io.github.pyralis.presentation;

/** Fixed simulation time never accumulates while a modal/focus pause is active. */
public final class FixedStepClock {
    public static final float STEP = 1f / 60f;
    private float accumulated;
    public int advance(float delta, boolean blocked, Runnable tick) {
        if (blocked) { accumulated = 0f; return 0; }
        accumulated += Math.min(Math.max(0f, delta), 0.25f);
        int steps = 0;
        while (accumulated >= STEP && steps < 8) { accumulated -= STEP; steps++; tick.run(); }
        if (steps == 8 && accumulated >= STEP) accumulated = 0f;
        return steps;
    }
    public void clear() { accumulated = 0f; }
}
