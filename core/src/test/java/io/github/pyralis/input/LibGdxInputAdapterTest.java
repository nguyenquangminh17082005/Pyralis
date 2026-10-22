package io.github.pyralis.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;

class LibGdxInputAdapterTest {
    @Test
    void movementIsNormalizedAndEveryClickIsPreservedOnce() {
        LibGdxInputAdapter adapter = new LibGdxInputAdapter();
        adapter.keyDown(Input.Keys.W);
        adapter.keyDown(Input.Keys.D);
        adapter.touchDown(120, 240, 0, Input.Buttons.LEFT);
        adapter.touchDown(130, 245, 0, Input.Buttons.LEFT);

        InputFrame first = adapter.captureFrame();
        InputFrame second = adapter.captureFrame();

        assertEquals(1f, first.movementDirection().len(), 0.0001f);
        assertEquals(2, first.primaryPresses().size());
        assertEquals(120, first.primaryPresses().get(0).screenX());
        assertEquals(130, first.primaryPresses().get(1).screenX());
        assertTrue(second.primaryPresses().isEmpty());
        assertEquals(1f, second.movementDirection().len(), 0.0001f);
    }

    @Test
    void keyReleaseStopsMovementAndRightClickIsPreserved() {
        LibGdxInputAdapter adapter = new LibGdxInputAdapter();
        adapter.keyDown(Input.Keys.A);
        adapter.touchDown(100, 100, 0, Input.Buttons.RIGHT);
        adapter.keyUp(Input.Keys.A);

        InputFrame frame = adapter.captureFrame();

        assertEquals(0f, frame.moveX(), 0f);
        assertTrue(frame.primaryPresses().isEmpty());
        assertEquals(1, frame.secondaryPresses().size());
        assertEquals(100, frame.secondaryPresses().get(0).screenX());
    }

    @Test
    void discreteActionsAreCapturedOncePerKeyPress() {
        LibGdxInputAdapter adapter = new LibGdxInputAdapter();
        adapter.keyDown(Input.Keys.Q);
        adapter.keyDown(Input.Keys.Q); // Ignore OS key repeat while held.
        adapter.keyUp(Input.Keys.Q);
        adapter.keyDown(Input.Keys.Q);
        adapter.keyDown(Input.Keys.NUM_1);

        InputFrame frame = adapter.captureFrame();
        InputFrame nextFrame = adapter.captureFrame();

        assertEquals(java.util.List.of(
                GameAction.TOGGLE_SKILL_AIM,
                GameAction.TOGGLE_SKILL_AIM,
                GameAction.USE_HEALTH_POTION), frame.actions());
        assertTrue(nextFrame.actions().isEmpty());
    }
}
