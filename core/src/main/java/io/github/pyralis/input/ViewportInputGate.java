package io.github.pyralis.input;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.BiPredicate;

/** Put after Stage and before gameplay so modals and letterbox margins consume gameplay input. */
public final class ViewportInputGate extends InputAdapter {
    private final Viewport viewport;
    private final BooleanSupplier blocked;
    private final IntSupplier windowHeight;
    private final BiPredicate<Integer, Integer> uiBlocks;
    public ViewportInputGate(Viewport viewport, BooleanSupplier blocked, IntSupplier windowHeight) {
        this(viewport, blocked, windowHeight, (x, y) -> false);
    }
    public ViewportInputGate(Viewport viewport, BooleanSupplier blocked, IntSupplier windowHeight,
                             BiPredicate<Integer, Integer> uiBlocks) {
        this.viewport = viewport; this.blocked = blocked; this.windowHeight = windowHeight;
        this.uiBlocks = uiBlocks;
    }
    public boolean contains(int x, int y) {
        return contains(x, y, windowHeight.getAsInt(), viewport.getScreenX(), viewport.getScreenY(),
                viewport.getScreenWidth(), viewport.getScreenHeight());
    }
    public static boolean contains(int x, int y, int windowHeight, int left, int bottom, int width, int height) {
        int invertedY = windowHeight - 1 - y;
        return x >= left && x < left + width && invertedY >= bottom && invertedY < bottom + height;
    }
    @Override public boolean touchDown(int x, int y, int pointer, int button) { return blocked.getAsBoolean() || !contains(x, y) || uiBlocks.test(x, y); }
    @Override public boolean touchUp(int x, int y, int pointer, int button) { return blocked.getAsBoolean() || !contains(x, y) || uiBlocks.test(x, y); }
    @Override public boolean keyDown(int keycode) { return blocked.getAsBoolean(); }
    @Override public boolean keyUp(int keycode) { return blocked.getAsBoolean(); }
}
