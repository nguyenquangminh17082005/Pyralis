package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.PathfindingBFS;
import java.util.List;

/** Cached four-neighbour path and gentle separation; never skips collision substeps. */
final class EnemyNavigation {
    private final EnemyCombatEntity enemy;
    private List<Vector2> path = List.of();
    private int waypoint;
    EnemyNavigation(EnemyCombatEntity enemy) { this.enemy = enemy; }
    void route(Vector2 goal, NavigationMap map) {
        path = PathfindingBFS.findPath(enemy.getWorldPosition(), goal, enemy.getHitboxSize(), map); waypoint = 0;
    }
    void clear() { path = List.of(); waypoint = 0; }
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
