package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.world.HazardZone;
import java.util.List;

/**
 * E5.1: Vẽ vùng cảnh báo và tác động của 5 bẫy 4x4 ở lớp sàn (dưới sprite).
 * Ẩn pha WAITING để bẫy xuất hiện động tại vị trí mới quanh nhân vật khi bắt đầu WARNING.
 */
final class HazardRenderer {
    private HazardRenderer() {}

    static void draw(ShapeRenderer shapes, List<HazardStateView> hazards) {
        if (hazards == null || hazards.isEmpty()) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (HazardStateView view : hazards) {
            if (view.isClosed() || view.phase() == HazardStateView.Phase.WAITING) continue;
            HazardZone z = view.zone();
            float p = view.progress();
            switch (view.phase()) {
                case WARNING -> {
                    shapes.setColor(1f, 0.45f, 0.06f, 0.16f + 0.24f * p);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());

                    float innerW = z.width() * p;
                    float innerH = z.height() * p;
                    shapes.setColor(1f, 0.26f, 0.04f, 0.28f);
                    shapes.rect(
                            z.x() + (z.width() - innerW) * 0.5f,
                            z.y() + (z.height() - innerH) * 0.5f,
                            innerW,
                            innerH
                    );
                }
                case ACTIVE -> {
                    float alpha = 0.52f - 0.18f * p;
                    shapes.setColor(0.95f, 0.12f, 0.12f, alpha);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case RECOVERING -> {
                    float alpha = 0.16f * (1f - p);
                    shapes.setColor(0.45f, 0.18f, 0.12f, alpha);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case WAITING, CLOSED -> {}
            }
        }
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (HazardStateView view : hazards) {
            if (view.isClosed() || view.phase() == HazardStateView.Phase.WAITING) continue;
            HazardZone z = view.zone();
            switch (view.phase()) {
                case WARNING -> {
                    shapes.setColor(1f, 0.76f, 0.18f, 0.92f);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                    shapes.line(z.x(), z.y(), z.x() + z.width(), z.y() + z.height());
                    shapes.line(z.x(), z.y() + z.height(), z.x() + z.width(), z.y());
                }
                case ACTIVE -> {
                    shapes.setColor(1f, 0.28f, 0.20f, 0.95f);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                    shapes.rect(z.x() + 0.08f, z.y() + 0.08f, z.width() - 0.16f, z.height() - 0.16f);
                }
                case RECOVERING -> {
                    shapes.setColor(0.55f, 0.30f, 0.25f, 0.30f * (1f - view.progress()));
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case WAITING, CLOSED -> {}
            }
        }
        shapes.end();
    }
}