package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.progression.CampaignSession;

/** Minimal E1 navigation; full HUD and pause/death overlays belong to E2. */
final class CampaignNavigationBar implements Disposable {
    private final PyralisGame game;
    private final Stage stage = new Stage(new FitViewport(1280, 720));
    private final Runnable clearGameplayInput;
    private boolean blockingGameplay;

    CampaignNavigationBar(PyralisGame game, CampaignSession campaign, Runnable clearGameplayInput) {
        this.game = game;
        this.clearGameplayInput = clearGameplayInput;
        Table root = new Table();
        root.setFillParent(true);
        root.top().pad(14f);
        String chapter = campaign.getCurrentChapterId().replace("chapter_", "");
        root.add(new Label(PlayableCharacterFactory.displayName(campaign.getCharacterId())
                + " · Chương " + chapter, game.skin())).expandX().left();
        TextButton menu = new TextButton("Về menu (Esc)", game.skin(), "small");
        menu.addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) { requestMenu(); }
        });
        root.add(menu).width(180f).height(42f);
        stage.addActor(root);
    }

    void requestMenu() {
        if (blockingGameplay) return;
        blockingGameplay = true;
        clearGameplayInput.run();
        Dialog confirmation = new Dialog("Về menu", game.skin()) {
            @Override protected void result(Object value) {
                clearGameplayInput.run();
                if (Boolean.TRUE.equals(value)) {
                    game.showMainMenu("");
                } else {
                    blockingGameplay = false;
                }
            }
        };
        confirmation.text("Tiếp tục sẽ bắt đầu lại từ checkpoint đầu chương.");
        confirmation.button("Về menu", true);
        confirmation.button("Chơi tiếp", false);
        confirmation.show(stage);
    }

    Stage stage() { return stage; }
    boolean blocksGameplay() { return blockingGameplay; }

    void render(float delta) {
        stage.getViewport().apply();
        stage.act(Math.min(delta, 0.05f));
        stage.draw();
    }

    @Override public void dispose() { stage.dispose(); }
}
