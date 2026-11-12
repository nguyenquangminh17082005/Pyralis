package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EnemyDefinition;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.PathfindingBFS;
import java.util.List;

public class MobController {
    public enum State { IDLE, CHASE_OR_POSITION, TELEGRAPH, ATTACK, RECOVER, DEAD }

    private static final float DETECTION_RADIUS = 8.0f;
    private static final float REPATH_INTERVAL = 0.25f;
    private static final float SEPARATION_RADIUS = 0.75f;
    private static final float SEPARATION_STRENGTH = 1.6f;

    private final EnemyCombatEntity mob;
    private final EnemyDefinition definition;
    private State state = State.IDLE;

    private float stateTimer = 0f;
    private float repathTimer = 0f;
    private List<Vector2> currentPath = List.of();
    private final Vector2 lockedAimDir = new Vector2(1f, 0f);

    public MobController(EnemyCombatEntity mob) {
        this.mob = mob;
        this.definition = EnemyDefinition.byId(mob.getDefinitionId());
    }

    public void update(
            float delta,
            Vector2 playerPos,
            List<EnemyCombatEntity> allRoomEnemies,
            NavigationMap map,
            EnemyAttackSink attackSink
    ) {
        if (!mob.isAlive()) {
            state = State.DEAD;
            return;
        }

        Vector2 mobPos = mob.getWorldPosition();
        float distToPlayer = mobPos.dst(playerPos);

        switch (state) {
            case IDLE -> {
                // Phát hiện trong bán kính 8 tile hoặc khi bị đánh (Mục 4.4)
                if (distToPlayer <= DETECTION_RADIUS || mob.isProvoked()) {
                    mob.setProvoked(true);
                    state = State.CHASE_OR_POSITION;
                    repathTimer = 0f;
                }
            }

            case CHASE_OR_POSITION -> {
                boolean hasLos = map.hasLineOfSight(mob.getWorldPosition(), playerPos, 0.1f);
                if (canStartAttack(distToPlayer, hasLos, playerPos, map)) {
                    lockAimDirection(playerPos);
                    state = State.TELEGRAPH;
                    stateTimer = definition.telegraphTime();
                    currentPath = List.of();
                } else {
                    repathTimer -= delta;
                    if (repathTimer <= 0f) {
                        repathTimer = REPATH_INTERVAL;
                        Vector2 goal = playerPos;
                        if (!mob.isMelee() && distToPlayer < definition.preferredMinRange()) {
                            Vector2 retreatTile = PathfindingBFS.findRangedPositionTile(
                                    mob.getWorldPosition(), playerPos,
                                    definition.preferredMinRange(), definition.attackRange(),
                                    mob.getHitboxSize(), map
                            );
                            if (retreatTile != null) {
                                goal = retreatTile;
                            }
                        }
                        currentPath = PathfindingBFS.findPath(mob.getWorldPosition(), goal, mob.getHitboxSize(), map);
                    }
                    moveWithSeparation(delta, playerPos, allRoomEnemies, map);
                }
            }

            case TELEGRAPH -> {
                stateTimer -= delta;
                // Khóa hướng ở cuối thời gian báo đòn
                if (stateTimer <= 0f) {
                    state = State.ATTACK;
                }
            }

            case ATTACK -> {
                executeAttack(attackSink);
                state = State.RECOVER;
                stateTimer = definition.recoverTime();
            }

            case RECOVER -> {
                stateTimer -= delta;
                if (stateTimer <= 0f) {
                    state = State.CHASE_OR_POSITION;
                }
            }

            case DEAD -> {}
        }
    }

    private boolean canStartAttack(float distToPlayer, boolean hasLos, Vector2 playerPos, NavigationMap map) {
        if (distToPlayer > definition.attackRange() || !hasLos) {
            return false;
        }
        if (mob.isMelee()) {
            return true;
        }
        // Quái tầm xa giữ khoảng cách 4-6 tile; nếu bị dồn góc không có chỗ lùi thì được đứng bắn (Mục 4.4)
        if (distToPlayer >= definition.preferredMinRange()) {
            return true;
        }
        Vector2 retreatTile = PathfindingBFS.findRangedPositionTile(
                mob.getWorldPosition(), playerPos,
                definition.preferredMinRange(), definition.attackRange(),
                mob.getHitboxSize(), map
        );
        return retreatTile == null || retreatTile.dst(mob.getWorldPosition()) < 0.35f;
    }

    private void moveWithSeparation(
            float delta,
            Vector2 playerPos,
            List<EnemyCombatEntity> allRoomEnemies,
            NavigationMap map
    ) {
        Vector2 desiredVel = new Vector2();
        if (!currentPath.isEmpty()) {
            Vector2 waypoint = currentPath.get(0);
            if (mob.getWorldPosition().dst(waypoint) < 0.15f) {
                currentPath = currentPath.subList(1, currentPath.size());
            }
            if (!currentPath.isEmpty()) {
                desiredVel.set(currentPath.get(0)).sub(mob.getWorldPosition()).nor();
            }
        } else if (map.hasLineOfSight(mob.getWorldPosition(), playerPos, mob.getHitboxSize() * 0.5f)) {
            desiredVel.set(playerPos).sub(mob.getWorldPosition()).nor();
        }

        // Lực tách nhẹ giữa các quái để giảm chồng hình (Mục 4.4)
        Vector2 separation = new Vector2();
        for (EnemyCombatEntity other : allRoomEnemies) {
            if (other.getId() == mob.getId() || !other.isAlive()) {
                continue;
            }
            Vector2 mobPosition = mob.getWorldPosition();
            float dist = mobPosition.dst(other.getWorldPosition());
            if (dist > 0.0001f && dist < SEPARATION_RADIUS) {
                Vector2 push = mobPosition.sub(other.getWorldPosition()).nor()
                        .scl((SEPARATION_RADIUS - dist) / SEPARATION_RADIUS);
                separation.add(push);
            }
        }

        Vector2 finalDir = desiredVel.add(separation.scl(SEPARATION_STRENGTH));
        if (finalDir.len2() > 0.0001f) {
            finalDir.nor().scl(mob.getMoveSpeed() * delta);
            tryMoveAxisSeparated(finalDir.x, finalDir.y, map);
        }
    }

    private void tryMoveAxisSeparated(float dx, float dy, NavigationMap map) {
        Vector2 position = mob.getWorldPosition();
        float nextX = position.x + dx;
        if (map.canFitAt(nextX, position.y, mob.getHitboxSize())) {
            position.x = nextX;
            mob.setWorldPosition(position.x, position.y);
        }
        position = mob.getWorldPosition();
        float nextY = position.y + dy;
        if (map.canFitAt(position.x, nextY, mob.getHitboxSize())) {
            mob.setWorldPosition(position.x, nextY);
        }
    }

    private void lockAimDirection(Vector2 playerPos) {
        Vector2 delta = new Vector2(playerPos).sub(mob.getWorldPosition());
        if (delta.len2() > 0.0001f) {
            lockedAimDir.set(delta).nor();
        }
    }

    private void executeAttack(EnemyAttackSink sink) {
        if (mob.isMelee()) {
            sink.onMeleeStrike(mob, mob.getAttackPower(), mob.getBasicDamageType(), mob.getAttackRange());
        } else {
            // Tu Sĩ Lạc Hồn bắn viên đạn phép lớn dễ nhìn hơn Cung Thủ (Mục 4.2)
            float radius = "lost_acolyte".equals(mob.getDefinitionId()) ? 0.18f : 0.10f;
            float projSpeed = "lost_acolyte".equals(mob.getDefinitionId()) ? 6.5f : 8.0f;
            sink.onSpawnProjectile(
                    mob, mob.getWorldPosition(), new Vector2(lockedAimDir),
                    projSpeed, mob.getAttackRange(), radius,
                    mob.getAttackPower(), mob.getBasicDamageType()
            );
        }
    }

    public State getState() { return state; }
    public Vector2 getLockedAimDir() { return new Vector2(lockedAimDir); }
}
