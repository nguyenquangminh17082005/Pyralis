package io.github.pyralis;

import com.badlogic.gdx.Game;
import io.github.pyralis.presentation.GameScreen;

/** Application entry point for the desktop prototype. */
public final class PyralisGame extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }
}
