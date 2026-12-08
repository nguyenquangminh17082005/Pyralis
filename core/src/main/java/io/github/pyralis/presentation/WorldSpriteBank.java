package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.EnemyCombatEntity;
import java.util.HashMap;
import java.util.Map;

/** Reads frame/anchor metadata; physical bounds never come from the image dimensions. */
final class WorldSpriteBank implements AutoCloseable {
    private record Sheet(Texture texture, JsonValue data) {}
    private final Map<String, Sheet> sheets = new HashMap<>();
    static String enemyAsset(String id) {
        return switch (id) {
            case "ash_soldier" -> "enemies/ash-soldier";
            case "cinder_archer" -> "enemies/cinder-archer";
            case "lost_acolyte" -> "enemies/lost-priest";
            case "warden" -> "bosses/ash-gate-warden";
            case "priest" -> "bosses/soulbound-hierophant";
            case "old_king" -> "bosses/old-king-spirit";
            default -> throw new IllegalArgumentException("No sprite for " + id);
        };
    }
    private Sheet sheet(String assetId) {
        return sheets.computeIfAbsent(assetId, id -> {
            var directory = GameAssetDirectory.locate();
            JsonValue data = new JsonReader().parse(Gdx.files.absolute(directory.resolve("data/animations/" + id + ".json").toString()));
            Texture texture = new Texture(Gdx.files.absolute(directory.resolve(data.getString("texture")).toString()));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return new Sheet(texture, data);
        });
    }
    void draw(SpriteBatch batch, String playerClass, CombatEntity entity, boolean walking,
              boolean facingLeft, float time) {
        draw(batch,playerClass,entity,walking ? "walk" : "idle",facingLeft,time,-1);
    }
    void draw(SpriteBatch batch, String playerClass, CombatEntity entity, String animationName,
              boolean facingLeft, float time, float progress) {
        String id = entity instanceof EnemyCombatEntity enemy ? enemyAsset(enemy.getDefinitionId()) : playerClass;
        Sheet sheet = sheet(id); JsonValue data = sheet.data();
        int width = data.getInt("frameWidth"), height = data.getInt("frameHeight");
        JsonValue animations = data.get("animations");
        JsonValue animation = animations.get(animationName);
        if (animation == null) animation = animations.get("idle");
        int[] frames = animation.get("frames").asIntArray();
        int index = progress >= 0 ? Math.min(frames.length-1,(int)(Math.max(0,progress)*frames.length))
                : (int)(time / animation.getFloat("frameDurationSeconds",.14f));
        int frame = frames[animation.getBoolean("loop", true) ? index % frames.length : Math.min(index, frames.length - 1)];
        JsonValue anchor = data.get("originBottomLeftPixels");
        float originX = anchor.getFloat("x") / 32f, originY = anchor.getFloat("y") / 32f;
        float groundY = entity.getPosition().getY() - entity.getHitbox().getHeight() / 2f + 0.05f;
        batch.draw(sheet.texture(), entity.getPosition().getX() - originX, groundY - originY,
                width / 32f, height / 32f, frame % data.getInt("columns") * width,
                frame / data.getInt("columns") * height, width, height, facingLeft, false);
    }
    @Override public void close() { sheets.values().forEach(sheet -> sheet.texture().dispose()); sheets.clear(); }
}
