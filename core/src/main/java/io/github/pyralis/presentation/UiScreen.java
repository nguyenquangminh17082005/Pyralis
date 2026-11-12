package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.pyralis.PyralisGame;

/** Common Scene2D lifecycle; the game owns the shared Skin for the full app lifetime. */
abstract class UiScreen implements Screen {
    protected static final float DESIGN_WIDTH = 1280f;
    protected static final float DESIGN_HEIGHT = 720f;

    protected final PyralisGame game;
    protected final Stage stage;

    UiScreen(PyralisGame game) {
        this.game = game;
        this.stage = new Stage(new FitViewport(DESIGN_WIDTH, DESIGN_HEIGHT));
        UiAudio.install(stage, game.audio());
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.055f, 0.045f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        stage.getViewport().apply();
        stage.act(Math.min(delta, 0.05f));
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == stage) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
