package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.ui.*;
import io.github.pyralis.PyralisGame;

public final class SettingsScreen extends UiScreen {
    public SettingsScreen(PyralisGame game) {
        super(game);
        Table root = new Table(); root.setFillParent(true); stage.addActor(root);
        root.add(new Label("Thiết lập âm thanh", game.skin(), "title")).padBottom(25).row();
        Table panel = new Table(); panel.setBackground(game.skin().getDrawable("panel"));
        panel.add(new AudioSettingsPanel(game, () -> game.showMainMenu("")));
        root.add(panel);
    }
}
