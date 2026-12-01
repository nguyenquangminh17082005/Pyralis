package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.world.HazardZone;
import java.util.List;

/**
 * E5.1: Vẽ vùng cảnh báo và tác động bẫy 4x4 ở lớp sàn (dưới sprite).
 * Chỉ đọc snapshot HazardStateView từ C5.1, tuyệt đối không tự tạo damage.
 */
final class HazardRenderer {
    private HazardRenderer() {}

    static void draw(ShapeRenderer shapes, List<HazardStateView> hazards) {
        if (hazards == null || hazards.isEmpty()) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Lớp nền bán trong suốt để không che nhân vật và đường né
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (HazardStateView view : hazards) {
            if (view.isClosed()) continue;
            HazardZone z = view.zone();
            float p = view.progress();
            switch (view.phase()) {
                case WAITING -> {
                    shapes.setColor(0.18f, 0.08f, 0.08f, 0.14f);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case WARNING -> {
                    // Nền cam đậm dần theo tiến độ báo trước
                    shapes.setColor(1f, 0.48f, 0.08f, 0.14f + 0.20f * p);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());

                    // Khung tiến độ mở rộng từ tâm ra ngoài cho người chơi canh nhịp né
                    float innerW = z.width() * p;
                    float innerH = z.height() * p;
                    shapes.setColor(1f, 0.30f, 0.05f, 0.22f);
                    shapes.rect(
                            z.x() + (z.width() - innerW) * 0.5f,
                            z.y() + (z.height() - innerH) * 0.5f,
                            innerW,
                            innerH
                    );
                }
                case ACTIVE -> {
                    // Pha tác động: đỏ rực rồi dịu nhẹ dần, vẫn giữ alpha <= 0.48 để thấy rõ hitbox
                    float alpha = 0.48f - 0.16f * p;
                    shapes.setColor(0.95f, 0.14f, 0.14f, alpha);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case RECOVERING -> {
                    // Pha nghỉ: tàn lửa nguội dần báo hiệu an toàn
                    float alpha = 0.16f * (1f - p);
                    shapes.setColor(0.45f, 0.18f, 0.12f, alpha);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case CLOSED -> {}
            }
        }
        shapes.end();

        // Lớp viền và lưới 4x4 giúp nhìn rõ biên vùng bẫy
        shapes.begin(ShapeRenderer.ShapeType.Line);
        for (HazardStateView view : hazards) {
            if (view.isClosed()) continue;
            HazardZone z = view.zone();
            switch (view.phase()) {
                case WAITING -> {
                    shapes.setColor(0.65f, 0.35f, 0.25f, 0.30f);
                    shapes.rect(z.x(), z.y(), z.width(), z.height());
                }
                case WARNING -> {
                    shapes.setColor(1f, 0.72f, 0.18f, 0.85f);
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
                case CLOSED -> {}
            }
        }
        shapes.end();
    }
}