package io.github.pyralis.presentation;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import java.util.HashSet;
import java.util.Set;

/** Visual-only currency particles. This class has no wallet or campaign reference. */
final class RewardFlights {
    private final Stage stage;
    private final Skin skin;
    private final Set<String> seen = new HashSet<>();
    private int active;
    RewardFlights(Stage stage, Skin skin) { this.stage = stage; this.skin = skin; }
    boolean show(RewardVisualEvent event, float x, float y, float targetX, float targetY) {
        if (!seen.add(event.id())) return false;
        int particles = Math.min(4, event.amount());
        for (int i = 0; i < particles; i++) {
            Image image = new Image(skin.getDrawable(event.currency() == RewardVisualEvent.Currency.GOLD ? "icon-gold" : "icon-soul"));
            image.setSize(22, 22); image.setPosition(x + i * 6, y + i * 4);
            image.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
            stage.addActor(image); active++;
            image.addAction(Actions.sequence(Actions.delay(i * 0.04f),
                    Actions.moveTo(targetX, targetY, 0.65f, Interpolation.pow2In), Actions.fadeOut(0.12f),
                    Actions.run(() -> active--), Actions.removeActor()));
        }
        return true;
    }
    int activeCount() { return active; }
}
