package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;

final class CombatGeometry {
    private CombatGeometry() {}
    static Vector2 point(CombatEntity actor) { return new Vector2(actor.getPosition().getX(), actor.getPosition().getY()); }
    static Vector2 direction(Position direction) {
        if (direction == null || !Float.isFinite(direction.getX()) || !Float.isFinite(direction.getY())) return null;
        Vector2 result = new Vector2(direction.getX(), direction.getY());
        return result.isZero(.00001f) ? null : result.nor();
    }
    static boolean inRange(CombatEntity origin, CombatEntity target, float range) {
        return point(origin).dst2(point(target)) <= range * range + .000001f;
    }
    static boolean inCone(CombatEntity origin, CombatEntity target, Vector2 aim, float range, float angle) {
        Vector2 delta = point(target).sub(point(origin));
        if (delta.len2() > range * range + .000001f) return false;
        return delta.isZero(.00001f) || aim.dot(delta.nor()) + .000001f >= (float) Math.cos(Math.toRadians(angle * .5f));
    }
    /** Earliest intersection against the target AABB expanded by projectile radius. */
    static float segmentFraction(Vector2 start, Vector2 end, CombatEntity target, float radius) {
        float halfX = target.getHitbox().getWidth() * .5f + radius;
        float halfY = target.getHitbox().getHeight() * .5f + radius;
        float headExtra = target.getTeam() == io.github.pyralis.model.Team.ENEMY
                ? target.getHitbox().getHeight() * 0.85f
                : 0f;
        float min = 0, max = 1;
        float[] starts = {start.x, start.y}, deltas = {end.x - start.x, end.y - start.y};
        float[] los = {target.getPosition().getX() - halfX, target.getPosition().getY() - halfY};
        float[] his = {target.getPosition().getX() + halfX, target.getPosition().getY() + halfY + headExtra};
        for (int axis = 0; axis < 2; axis++) {
            float lo = los[axis], hi = his[axis];
            if (Math.abs(deltas[axis]) < .0000001f) {
                if (starts[axis] < lo || starts[axis] > hi) return Float.POSITIVE_INFINITY;
                continue;
            }
            float a = (lo - starts[axis]) / deltas[axis], b = (hi - starts[axis]) / deltas[axis];
            min = Math.max(min, Math.min(a, b)); max = Math.min(max, Math.max(a, b));
            if (min > max) return Float.POSITIVE_INFINITY;
        }
        return min;
    }
}
