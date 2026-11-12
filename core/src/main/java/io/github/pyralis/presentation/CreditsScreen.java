package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.pyralis.PyralisGame;

public final class CreditsScreen extends UiScreen {
    public CreditsScreen(PyralisGame game) {
        super(game);
        Table root = new Table(); root.setFillParent(true); root.pad(24); stage.addActor(root);
        root.add(new Label("Credits & nguồn", game.skin(), "title")).padBottom(14).row();
        Label text = new Label(game.asset("data/credits.txt").readString("UTF-8"), game.skin()); text.setWrap(true);
        Table document = new Table(); document.pad(14).add(text).width(990).top().left();
        ScrollPane pane = new ScrollPane(document, new ScrollPane.ScrollPaneStyle()); pane.setScrollingDisabled(true, false);
        root.add(pane).width(1050).height(510).row();
        TextButton back = new TextButton("Quay lại menu", game.skin(), "small"); back.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) { game.showMainMenu(""); }
        });
        root.add(back).width(220).height(42).padTop(14); stage.setScrollFocus(pane);
    }
}
