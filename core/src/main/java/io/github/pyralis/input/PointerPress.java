package io.github.pyralis.input;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;

/** A discrete left-button press in screen coordinates. Convert it after the camera updates. */
public record PointerPress(int screenX, int screenY) {
    public Vector2 toWorld(Viewport viewport) {
        Vector2 world = new Vector2(screenX, screenY);
        viewport.unproject(world);
        return world;
    }
}
