package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonReader;
import io.github.pyralis.assets.GameAssetDirectory;
import java.util.HashMap;
import java.util.Map;

/** Loads the existing pixel strips once per room. Never changes collision or damage. */
final class CombatEffectBank implements AutoCloseable {
    private record Effect(Texture texture, TextureRegion[] frames, float duration, boolean loop,
                          float originX, float originY, float width, float height) {}
    private final Map<String, Effect> effects = new HashMap<>();
    CombatEffectBank() {
        var root = GameAssetDirectory.locate();
        var data = new JsonReader().parse(Gdx.files.absolute(root.resolve("data/animations/combat-effects.json").toString()));
        try {
            for (var node : data.get("effects")) {
                var texture = new Texture(Gdx.files.absolute(root.resolve(node.getString("texture")).toString()));
                texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                int w = node.getInt("frameWidth"), h = node.getInt("frameHeight"), columns = node.getInt("columns");
                var frames = new TextureRegion[columns * node.getInt("rows")];
                for (int i = 0; i < frames.length; i++) frames[i] = new TextureRegion(texture, i % columns * w, i / columns * h, w, h);
                var origin = node.get("originBottomLeftPixels");
                effects.put(node.getString("id"), new Effect(texture, frames, node.getFloat("frameDurationSeconds"),
                        node.getBoolean("loop"), origin.getFloat("x") / 32f, origin.getFloat("y") / 32f, w / 32f, h / 32f));
            }
        } catch (RuntimeException error) { close(); throw error; }
    }
    void draw(SpriteBatch batch, String id, float x, float y, float angle, float age, float scale) {
        var effect = effects.get(id);
        int frame = (int)(Math.max(0, age) / effect.duration());
        if (effect.loop()) frame %= effect.frames().length;
        else if (frame >= effect.frames().length) return;
        batch.draw(effect.frames()[frame], x - effect.originX(), y - effect.originY(),
                effect.originX(), effect.originY(), effect.width(), effect.height(), scale, scale, angle);
    }
    @Override public void close() { effects.values().forEach(effect -> effect.texture().dispose()); effects.clear(); }
}
