package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.pyralis.combat.CombatHitEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/** E3.1: Floating damage/crit numbers driven strictly by authoritative CombatHitEvent. */
final class DamageNumberRenderer {
    private static final float DURATION_SECONDS = 0.65f;
    private static final int MAX_ACTIVE = 64;

    private record Entry(int damage, boolean crit, boolean hitPlayer, float x, float y, float startedAt) {}

    private final Deque<Entry> entries = new ArrayDeque<>();
    private final Set<String> seenHitIds = new HashSet<>();
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector3 projected = new Vector3();
    private final Vector2 stagePos = new Vector2();
    private String currentRoomInstanceId;
    private float clock;

    void onHit(CombatHitEvent hit, long playerId) {
        if (hit == null) return;
        syncRoom(hit.roomInstanceId());
        if (!seenHitIds.add(hit.hitId())) return;
        if (seenHitIds.size() > 2048) seenHitIds.clear();
        while (entries.size() >= MAX_ACTIVE) entries.removeFirst();
        entries.addLast(new Entry(
                hit.finalDamage(),
                hit.crit(),
                hit.targetId() == playerId,
                hit.x(),
                hit.y(),
                clock
        ));
    }

    void render(Stage stage, BitmapFont font, CameraRig camera, String roomInstanceId, float delta, boolean paused) {
        syncRoom(roomInstanceId);
        if (!paused && delta > 0f) {
            clock += Math.min(delta, 0.05f);
        }
        if (entries.isEmpty()) return;

        Iterator<Entry> iterator = entries.iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            if (clock - entry.startedAt() >= DURATION_SECONDS) {
                iterator.remove();
            }
        }
        if (entries.isEmpty()) return;

        stage.getViewport().apply();
        Batch batch = stage.getBatch();
        batch.setProjectionMatrix(stage.getCamera().combined);

        float stageWidth = stage.getViewport().getWorldWidth();
        float stageHeight = stage.getViewport().getWorldHeight();
        float oldScaleX = font.getData().scaleX;
        float oldScaleY = font.getData().scaleY;
        Color oldColor = font.getColor().cpy();

        batch.begin();
        for (Entry entry : entries) {
            float age = Math.max(0f, clock - entry.startedAt());
            float progress = Math.min(1f, age / DURATION_SECONDS);
            float alpha = 1f - progress;

            projected.set(entry.x(), entry.y(), 0f);
            camera.camera().project(
                    projected,
                    camera.viewport().getScreenX(),
                    camera.viewport().getScreenY(),
                    camera.viewport().getScreenWidth(),
                    camera.viewport().getScreenHeight()
            );
            stagePos.set(projected.x, Gdx.graphics.getHeight() - projected.y);
            stage.screenToStageCoordinates(stagePos);

            String text = entry.hitPlayer()
                    ? "-" + entry.damage() + (entry.crit() ? "!" : "")
                    : entry.damage() + (entry.crit() ? "!" : "");

            float scale = entry.crit() ? 1.3f : 1.0f;
            font.getData().setScale(oldScaleX * scale, oldScaleY * scale);
            layout.setText(font, text);

            float drawX = Math.max(12f, Math.min(stageWidth - layout.width - 12f, stagePos.x - layout.width / 2f));
            float drawY = Math.max(layout.height + 12f, Math.min(stageHeight - 12f, stagePos.y + 24f + progress * 42f));

            font.setColor(0f, 0f, 0f, alpha * 0.75f);
            font.draw(batch, text, drawX + 1.5f, drawY - 1.5f);

            if (entry.hitPlayer()) {
                font.setColor(1f, 0.32f, 0.32f, alpha);
            } else if (entry.crit()) {
                font.setColor(1f, 0.84f, 0.2f, alpha);
            } else {
                font.setColor(1f, 1f, 1f, alpha);
            }
            font.draw(batch, text, drawX, drawY);
        }
        batch.end();

        font.getData().setScale(oldScaleX, oldScaleY);
        font.setColor(oldColor);
    }

    private void syncRoom(String roomInstanceId) {
        if (roomInstanceId != null && !roomInstanceId.equals(currentRoomInstanceId)) {
            currentRoomInstanceId = roomInstanceId;
            entries.clear();
            seenHitIds.clear();
            clock = 0f;
        }
    }

    void clear() {
        entries.clear();
        seenHitIds.clear();
        currentRoomInstanceId = null;
        clock = 0f;
    }
}