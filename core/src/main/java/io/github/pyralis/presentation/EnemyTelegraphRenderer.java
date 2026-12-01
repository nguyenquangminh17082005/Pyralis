package io.github.pyralis.presentation;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.EnemyStateView;
import io.github.pyralis.world.CollisionWorld;

/** Draws read-only AI warnings; wall clipping is visual and cannot produce a hit. */
final class EnemyTelegraphRenderer {
    private EnemyTelegraphRenderer() {}

    static void draw(ShapeRenderer shapes, EnemyStateView view, CollisionWorld collision) {
        var t = view.telegraph();
        if (t == null) return;
        if (view.phase2()) {
            shapes.setColor(1f, 0.22f, 0.18f, 0.75f);
        } else {
            shapes.setColor(1f, 0.55f, 0.1f, 0.62f);
        }
        switch (t.shape()) {
            case CIRCLE -> shapes.circle(t.x(), t.y(), t.range(), 32);
            case LINE -> {
                var direction = new Vector2(1, 0).setAngleDeg(t.degrees());
                var origin = new Vector2(t.x(), t.y());
                var end = new Vector2(direction).scl(t.range()).add(origin);
                collision.castSegment(origin, end, t.radius()).ifPresent(hit -> end.set(hit.x(), hit.y()));
                shapes.line(origin, end);
                var normal = new Vector2(-direction.y, direction.x).scl(t.radius());
                shapes.line(origin.x + normal.x, origin.y + normal.y, end.x + normal.x, end.y + normal.y);
                shapes.line(origin.x - normal.x, origin.y - normal.y, end.x - normal.x, end.y - normal.y);
            }
            case CONE -> {
                shapes.arc(t.x(), t.y(), t.range(), t.degrees() - t.cone() / 2, t.cone(), 32);
                ray(shapes, t, t.degrees() - t.cone() / 2, collision);
                ray(shapes, t, t.degrees() + t.cone() / 2, collision);
            }
            case FAN, RING -> {
                for (int i = 0; i < t.rays(); i++) {
                    ray(shapes, t, t.shape() == EnemyStateView.Shape.RING
                            ? i * 360f / t.rays()
                            : t.degrees() - t.cone() / 2 + i * 15, collision);
                }
            }
        }
    }

    private static void ray(ShapeRenderer shapes, EnemyStateView.Telegraph t, float degrees, CollisionWorld collision) {
        var origin = new Vector2(t.x(), t.y());
        var end = new Vector2(1, 0).setAngleDeg(degrees).scl(t.range()).add(origin);
        collision.castSegment(origin, end, t.radius()).ifPresent(hit -> end.set(hit.x(), hit.y()));
        shapes.line(origin, end);
    }
}