package io.github.pyralis.story;

/** Presentation time only; configure with the wrapped text height from the real font. */
public final class StoryPlayback {
    public static final float SPEED = 24f;
    private final boolean replay;
    private boolean scrolling, paused;
    private float offset, limit;
    public StoryPlayback(boolean replay) { this.replay = replay; }
    public void configure(float textHeight, float viewportHeight) {
        if (textHeight < 0 || viewportHeight <= 0) throw new IllegalArgumentException("Invalid reading area");
        scrolling = textHeight > viewportHeight;
        limit = scrolling ? (replay ? textHeight - viewportHeight : textHeight + viewportHeight) : 0;
        offset = Math.min(offset, limit);
    }
    public void advance(float seconds) {
        if (!replay && scrolling && !paused) offset = Math.min(limit, offset + SPEED * Math.max(0, seconds));
    }
    public void seek(float value) { if (replay) offset = Math.max(0, Math.min(limit, value)); }
    public void pause() { paused = true; }
    public void togglePause() { paused = !paused; }
    public boolean paused() { return paused; }
    public boolean scrolling() { return scrolling; }
    public boolean replay() { return replay; }
    public boolean finished() { return offset >= limit; }
    public float offset() { return offset; }
    public float limit() { return limit; }
}
