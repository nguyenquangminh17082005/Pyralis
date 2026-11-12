package io.github.pyralis.presentation;

/** Presentation clock and input gates; no combat or progression decisions live here. */
public final class GameplayFlow {
    public enum Overlay { NONE, PAUSE, PORTAL, SHOP, STORY, FAILURE, VICTORY }
    private Overlay overlay = Overlay.NONE;
    private float deathElapsed;
    public Overlay overlay() { return overlay; }
    public boolean blocksGameplay() { return overlay != Overlay.NONE; }
    public void show(Overlay next) {
        if (overlay == Overlay.FAILURE && next != Overlay.FAILURE) return;
        if (next == Overlay.FAILURE && overlay != Overlay.FAILURE) deathElapsed = 0f;
        overlay = next;
    }
    public void advancePresentation(float delta) {
        if (overlay == Overlay.FAILURE) deathElapsed = Math.min(0.4f, deathElapsed + Math.max(0f, delta));
    }
    public float grayscale() { return Math.min(1f, deathElapsed / 0.4f); }
}
