package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.controller.HazardMovementConfig;
import io.github.pyralis.controller.HazardStateView;
import java.util.List;

/** Room-owned sheet drawn on the floor below actors. Damage belongs to combat. */
final class HazardRenderer implements AutoCloseable {
    private final Texture texture;
    private final TextureRegion[] frames = new TextureRegion[4];

    HazardRenderer() {
        texture = new Texture(Gdx.files.absolute(GameAssetDirectory.locate()
                .resolve("sprites/hazards/spike-trap.png").toString()));
        if (texture.getWidth() != 128 || texture.getHeight() != 32) {
            texture.dispose();
            throw new IllegalArgumentException("Spike sheet must be 128x32");
        }
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        for (int i = 0; i < 4; i++) frames[i] = new TextureRegion(texture, i * 32, 0, 32, 32);
    }

    private static boolean shouldDrawSprite(HazardStateView view) {
        if (view.isClosed() || view.phase() == HazardStateView.Phase.WAITING) return false;
        if (view.phase() == HazardStateView.Phase.RECOVERING) {
            float elapsed = Math.max(0f, view.phaseDurationSeconds() - view.remainingSeconds());
            return elapsed < HazardMovementConfig.SPIKE_RETRACT_SECONDS;
        }
        return true;
    }

    void draw(SpriteBatch batch, ShapeRenderer shapes, List<HazardStateView> hazards) {
        if (hazards == null || hazards.isEmpty()) return;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (var view : hazards) {
            if (!view.isWarning() && !view.isActive()) continue;
            var z = view.zone();
            if (view.isWarning()) shapes.setColor(1, .48f, .08f, .10f + .15f * view.progress());
            else shapes.setColor(.95f, .14f, .14f, .20f);
            shapes.rect(z.x(), z.y(), z.width(), z.height());
        }
        shapes.end();

        batch.begin();
        for (var view : hazards) {
            if (!shouldDrawSprite(view)) continue;
            var z = view.zone();
            var frame = frames[SpikeTrapAnimation.frame(view)];
            if (view.isWarning()) batch.setColor(1, .8f - .3f * view.progress(), .4f, 1);
            else batch.setColor(Color.WHITE);
            for (float x = 0; x < z.width(); x++)
                for (float y = 0; y < z.height(); y++)
                    batch.draw(frame, z.x() + x, z.y() + y,
                            Math.min(1, z.width() - x), Math.min(1, z.height() - y));
        }
        batch.setColor(Color.WHITE);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (var view : hazards) {
            if (!view.isWarning() && !view.isActive()) continue;
            if (view.isWarning()) shapes.setColor(1, .72f, .18f, .95f);
            else shapes.setColor(1, .28f, .20f, .95f);
            var z = view.zone();
            shapes.rect(z.x(), z.y(), z.width(), z.height());
        }
        shapes.end();
    }

    @Override
    public void close() {
        texture.dispose();
    }
}