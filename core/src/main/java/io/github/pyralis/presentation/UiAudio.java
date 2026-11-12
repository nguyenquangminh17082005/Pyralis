package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.audio.AudioService;

/** One listener per Stage; no per-frame hover sounds or duplicate purchase clicks. */
final class UiAudio {
    private UiAudio() {}
    static void install(Stage stage, AudioService audio) {
        stage.getRoot().addListener(new ChangeListener() {
            @Override public void changed(ChangeEvent event, Actor actor) {
                if (!(event.getTarget() instanceof TextButton button) || button.isDisabled()) return;
                String name = button.getName();
                if (name != null && (name.startsWith("buy-") || name.startsWith("upgrade-") || name.startsWith("audio-"))) return;
                Gdx.app.postRunnable(() -> audio.ui("ui-click"));
            }
        });
        stage.getRoot().addListener(new InputListener() {
            @Override public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer != -1) return;
                Actor target = event.getTarget();
                while (target != null && !(target instanceof TextButton)) target = target.getParent();
                if (target instanceof TextButton button && !button.isDisabled()
                        && (fromActor == null || !fromActor.isDescendantOf(button))) audio.ui("ui-hover");
            }
        });
    }
}
