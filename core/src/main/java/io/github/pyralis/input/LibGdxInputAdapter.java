package io.github.pyralis.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Converts libGDX events into framework-neutral per-frame input. Register after UI processors. */
public final class LibGdxInputAdapter extends InputAdapter {
    private final boolean[] pressedKeys = new boolean[Input.Keys.MAX_KEYCODE + 1];
    private final Deque<PointerPress> pendingPrimaryPresses = new ArrayDeque<>();
    private final Deque<PointerPress> pendingSecondaryPresses = new ArrayDeque<>();
    private final Deque<GameAction> pendingActions = new ArrayDeque<>();

    @Override
    public boolean keyDown(int keycode) {
        if (isValidKey(keycode)) {
            if (!pressedKeys[keycode]) {
                actionForKey(keycode).ifPresent(pendingActions::addLast);
            }
            pressedKeys[keycode] = true;
        }
        return false;
    }

    @Override
    public boolean keyUp(int keycode) {
        if (isValidKey(keycode)) {
            pressedKeys[keycode] = false;
        }
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (pointer == 0 && button == Input.Buttons.LEFT) {
            pendingPrimaryPresses.addLast(new PointerPress(screenX, screenY));
        } else if (pointer == 0 && button == Input.Buttons.RIGHT) {
            pendingSecondaryPresses.addLast(new PointerPress(screenX, screenY));
        }
        return false;
    }

    public InputFrame captureFrame() {
        float x = axis(Input.Keys.D, Input.Keys.A);
        float y = axis(Input.Keys.W, Input.Keys.S);
        Vector2 direction = new Vector2(x, y);
        if (direction.len2() > 1f) {
            direction.nor();
        }

        List<PointerPress> presses = new ArrayList<>(pendingPrimaryPresses);
        pendingPrimaryPresses.clear();
        List<PointerPress> secondaryPresses = new ArrayList<>(pendingSecondaryPresses);
        pendingSecondaryPresses.clear();
        List<GameAction> actions = new ArrayList<>(pendingActions);
        pendingActions.clear();
        return new InputFrame(direction.x, direction.y, presses, secondaryPresses, actions);
    }

    public void clear() {
        java.util.Arrays.fill(pressedKeys, false);
        pendingPrimaryPresses.clear();
        pendingSecondaryPresses.clear();
        pendingActions.clear();
    }

    private float axis(int positiveKey, int negativeKey) {
        return (isPressed(positiveKey) ? 1f : 0f) - (isPressed(negativeKey) ? 1f : 0f);
    }

    private boolean isPressed(int keycode) {
        return isValidKey(keycode) && pressedKeys[keycode];
    }

    private boolean isValidKey(int keycode) {
        return keycode >= 0 && keycode < pressedKeys.length;
    }

    private java.util.Optional<GameAction> actionForKey(int keycode) {
        return switch (keycode) {
            // Q is the proposed skill-aim key in SPEC_PYRALIS.md; keep bindings here
            // so the group can change them without touching controllers or game rules.
            case Input.Keys.Q -> java.util.Optional.of(GameAction.TOGGLE_SKILL_AIM);
            case Input.Keys.SPACE -> java.util.Optional.of(GameAction.DASH);
            case Input.Keys.NUM_1 -> java.util.Optional.of(GameAction.USE_HEALTH_POTION);
            case Input.Keys.NUM_2 -> java.util.Optional.of(GameAction.USE_MANA_POTION);
            case Input.Keys.E -> java.util.Optional.of(GameAction.INTERACT);
            case Input.Keys.ESCAPE -> java.util.Optional.of(GameAction.BACK);
            default -> java.util.Optional.empty();
        };
    }
}
