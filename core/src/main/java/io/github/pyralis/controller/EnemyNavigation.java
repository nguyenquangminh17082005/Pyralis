package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.PathfindingBFS;
import java.util.List;

/** Cached four-neighbour path and gentle separation; never skips collision substeps. */
final class EnemyNavigation {
    private static final float DASH_PROBE_STEP = .1f;
    private static final float WALK_PROBE_STEP = .15f;
    private static final float[] PREP_RADII = { 1.5f, 2.25f, 3.0f, 4.0f };
    private static final int PREP_DIRECTIONS = 16;

    private final EnemyCombatEntity enemy;
    private List<Vector2> path = List.of();
    private int waypoint;

    EnemyNavigation(EnemyCombatEntity enemy) { this.enemy = enemy; }

    void route(Vector2 goal, NavigationMap map) {
        path = PathfindingBFS.findPath(enemy.getWorldPosition(), goal, enemy.getHitboxSize(), map);
        waypoint = 0;
    }

    void clear() {
        path = List.of();
        waypoint = 0;
    }

    /** Đo quãng đường tối đa (tile) mà hitbox có thể lao thẳng theo dir trước khi chạm tường. */
    static float dashClearance(Vector2 start, Vector2 dir, float hitboxSize, NavigationMap map, float maxDist) {
        Vector2 n = new Vector2(dir);
        if (n.isZero(.00001f)) return 0f;
        n.nor();
        float traveled = 0f;
        while (traveled < maxDist) {
            float next = Math.min(maxDist, traveled + DASH_PROBE_STEP);
            float x = start.x + n.x * next;
            float y = start.y + n.y * next;
            if (!map.canFitAt(x, y, hitboxSize)) return traveled;
            traveled = next;
        }
        return traveled;
    }

    /** Kiểm tra có thể đi thẳng không vướng tường giữa hai điểm với hitboxSize hay không. */
    static boolean canWalkStraight(Vector2 start, Vector2 goal, float hitboxSize, NavigationMap map) {
        if (!map.canFitAt(goal.x, goal.y, hitboxSize)) return false;
        float dist = start.dst(goal);
        if (dist < .00001f) return true;
        int steps = Math.max(1, (int) Math.ceil(dist / WALK_PROBE_STEP));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            float x = start.x + (goal.x - start.x) * t;
            float y = start.y + (goal.y - start.y) * t;
            if (!map.canFitAt(x, y, hitboxSize)) return false;
        }
        return true;
    }

    /**
     * Chọn vị trí chuẩn bị hợp lệ trong phòng để boss thoát khỏi tường/góc và có đường lao hữu ích về phía player.
     * Trả về null nếu không tìm được điểm hợp lệ.
     */
    static Vector2 findDashPrepPoint(Vector2 bossPos, Vector2 playerPos, float hitboxSize,
                                     NavigationMap map, float minDashClearance) {
        Vector2 bestPoint = null;
        float bestScore = Float.NEGATIVE_INFINITY;
        Vector2 fallbackPoint = null;
        float fallbackClearance = .5f;

        for (float radius : PREP_RADII) {
            for (int i = 0; i < PREP_DIRECTIONS; i++) {
                double angle = (2.0 * Math.PI * i) / PREP_DIRECTIONS;
                float cx = bossPos.x + (float) Math.cos(angle) * radius;
                float cy = bossPos.y + (float) Math.sin(angle) * radius;
                if (!map.canFitAt(cx, cy, hitboxSize)) continue;

                Vector2 candidate = new Vector2(cx, cy);
                boolean straight = canWalkStraight(bossPos, candidate, hitboxSize, map);
                if (!straight && PathfindingBFS.findPath(bossPos, candidate, hitboxSize, map).isEmpty()) continue;

                Vector2 toPlayer = new Vector2(playerPos).sub(candidate);
                float distToPlayer = toPlayer.len();
                if (distToPlayer < .05f) continue;

                float clearance = dashClearance(candidate, toPlayer, hitboxSize, map, 5.0f);
                if (clearance >= minDashClearance) {
                    float score = Math.min(clearance, 3.5f) * 3.0f
                            - radius * .6f
                            - Math.abs(distToPlayer - 3.0f) * .3f
                            + (straight ? .5f : 0f);
                    if (score > bestScore) {
                        bestScore = score;
                        bestPoint = candidate;
                    }
                } else if (clearance > fallbackClearance) {
                    fallbackClearance = clearance;
                    fallbackPoint = candidate;
                }
            }
        }
        return bestPoint != null ? bestPoint : fallbackPoint;
    }

    /** Di chuyển boss tới điểm chuẩn bị bằng substep an toàn; trả về true nếu có dịch chuyển thực sự. */
    boolean moveTowards(float delta, Vector2 goal, NavigationMap map, float minSpeed) {
        Vector2 start = new Vector2(enemy.getWorldPosition());
        Vector2 position = enemy.getWorldPosition();
        while (waypoint < path.size() && position.dst2(path.get(waypoint)) < .15f * .15f) waypoint++;

        Vector2 direction = new Vector2();
        if (waypoint < path.size()) direction.set(path.get(waypoint)).sub(position);
        else if (goal != null) direction.set(goal).sub(position);

        float desiredDistance = direction.len();
        if (desiredDistance <= .00001f) return false;

        float speed = Math.max(enemy.getMoveSpeed(), minSpeed);
        float travel = Math.min(speed * delta, desiredDistance);
        direction.nor().scl(travel);

        int steps = Math.max(1, (int) Math.ceil(travel / .1f));
        for (int i = 0; i < steps; i++) {
            position = enemy.getWorldPosition();
            float dx = direction.x / steps;
            float dy = direction.y / steps;
            if (map.canFitAt(position.x + dx, position.y, enemy.getHitboxSize())) position.x += dx;
            if (map.canFitAt(position.x, position.y + dy, enemy.getHitboxSize())) position.y += dy;
            enemy.setWorldPosition(position.x, position.y);
        }
        return enemy.getWorldPosition().dst2(start) > .000001f;
    }

    void move(float delta, Vector2 goal, List<EnemyCombatEntity> others, NavigationMap map) {
        Vector2 position = enemy.getWorldPosition();
        while (waypoint < path.size() && position.dst2(path.get(waypoint)) < .12f * .12f) waypoint++;
        Vector2 direction = new Vector2();
        if (waypoint < path.size()) direction.set(path.get(waypoint)).sub(position);
        else if (goal != null && map.hasLineOfSight(position, goal, enemy.getHitboxSize() * .5f)) direction.set(goal).sub(position);
        float desiredDistance = direction.len();
        if (desiredDistance > .00001f) direction.nor();
        Vector2 separation = new Vector2();
        for (EnemyCombatEntity other : others) {
            if (other == enemy || !other.isAlive()) continue;
            Vector2 away = new Vector2(position).sub(other.getWorldPosition()); float distance = away.len();
            if (distance >= .75f) continue;
            if (distance < .00001f) {
                float sign = enemy.getId() < other.getId() ? -1 : 1;
                if (direction.isZero(.00001f)) away.set(0,sign);
                else away.set(direction.y*sign,-direction.x*sign);
            }
            separation.add(away.nor().scl((.75f - distance) / .75f));
        }
        direction.add(separation.scl(.55f));
        if (direction.isZero(.00001f)) return;
        float travel = enemy.getMoveSpeed() * delta;
        if (desiredDistance > .00001f) travel = Math.min(travel, desiredDistance);
        direction.nor().scl(travel);
        int steps = Math.max(1, (int)Math.ceil(travel / .1f));
        for (int i=0;i<steps;i++) {
            position = enemy.getWorldPosition(); float dx = direction.x / steps, dy = direction.y / steps;
            if (map.canFitAt(position.x + dx, position.y, enemy.getHitboxSize())) position.x += dx;
            if (map.canFitAt(position.x, position.y + dy, enemy.getHitboxSize())) position.y += dy;
            enemy.setWorldPosition(position.x, position.y);
        }
    }
}