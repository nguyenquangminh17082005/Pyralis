package io.github.pyralis.input;

import com.badlogic.gdx.math.Vector2;
import java.util.List;

/** Immutable gameplay input captured for one render frame. It contains no Gdx.input calls. */
public final class InputFrame {
    private final float moveX;
    private final float moveY;
    private final List<PointerPress> primaryPresses;
    private final List<PointerPress> secondaryPresses;
    private final List<GameAction> actions;

    public InputFrame(float moveX, float moveY, List<PointerPress> primaryPresses) {
        this(moveX, moveY, primaryPresses, List.of(), List.of());
    }

    public InputFrame(float moveX, float moveY, List<PointerPress> primaryPresses,
                      List<PointerPress> secondaryPresses, List<GameAction> actions) {
        Vector2 direction = new Vector2(moveX, moveY);
        if (direction.len2() > 1f) {
            direction.nor();
        }
        this.moveX = direction.x;
        this.moveY = direction.y;
        this.primaryPresses = List.copyOf(primaryPresses);
        this.secondaryPresses = List.copyOf(secondaryPresses);
        this.actions = List.copyOf(actions);
    }

    public float moveX() {
        return moveX;
    }

    public float moveY() {
        return moveY;
    }

    public Vector2 movementDirection() {
        return new Vector2(moveX, moveY);
    }

    /** Each element represents one click, even if several clicks arrive in one frame. */
    public List<PointerPress> primaryPresses() {
        return primaryPresses;
    }

    /** Each element represents one secondary-button press, such as right-click cancel. */
    public List<PointerPress> secondaryPresses() {
        return secondaryPresses;
    }

    /** Discrete gameplay commands pressed since the previous captured frame. */
    public List<GameAction> actions() {
        return actions;
    }

    public static InputFrame idle() {
        return new InputFrame(0f, 0f, List.of());
    }
}
