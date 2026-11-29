package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EnemyDefinition;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.PathfindingBFS;
import java.util.List;

/** Mob state machine. A successful telegraph produces exactly one sink command. */
public final class MobController {
    public enum State { IDLE, CHASE_OR_POSITION, TELEGRAPH, ATTACK, RECOVER, DEAD }
    private final EnemyCombatEntity mob;
    private final EnemyDefinition definition;
    private final EnemyNavigation navigation;
    private State state = State.IDLE;
    private float timer, repathTimer;
    private Vector2 retreat;
    private final Vector2 aim = new Vector2(1,0);
    public MobController(EnemyCombatEntity mob) {
        this.mob = mob; definition = EnemyDefinition.byId(mob.getDefinitionId()); navigation = new EnemyNavigation(mob);
    }
    public void update(float delta, Vector2 player, List<EnemyCombatEntity> enemies, NavigationMap map, EnemyAttackSink sink) {
        if (!mob.isAlive()) { state = State.DEAD; navigation.clear(); return; }
        if (delta <= 0) return;
        float distance = mob.getWorldPosition().dst(player);
        switch (state) {
            case IDLE -> {
                if (distance <= 8f || mob.isProvoked()) { mob.setProvoked(true); state = State.CHASE_OR_POSITION; repathTimer = 0; }
            }
            case CHASE_OR_POSITION -> {
                repathTimer -= delta;
                if (repathTimer <= .000001f) {
                    repathTimer = .25f;
                    retreat = !mob.isMelee() && distance < definition.preferredMinRange()
                            ? PathfindingBFS.findRangedPositionTile(mob.getWorldPosition(), player,
                                    definition.preferredMinRange(), definition.attackRange(), mob.getHitboxSize(), map) : null;
                    navigation.route(retreat == null ? player : retreat, map);
                }
                boolean cornered = retreat == null || retreat.dst2(mob.getWorldPosition()) < .12f * .12f;
                boolean positioned = mob.isMelee() || distance >= definition.preferredMinRange() || cornered;
                if (distance <= definition.attackRange() && positioned && map.hasLineOfSight(mob.getWorldPosition(), player, projectileRadius())) {
                    track(player); state = State.TELEGRAPH; timer = definition.telegraphTime(); navigation.clear();
                } else navigation.move(delta, retreat == null ? player : retreat, enemies, map);
            }
            case TELEGRAPH -> {
                track(player); float remaining = timer; timer -= delta;
                if (timer <= .000001f) {
                    state = State.ATTACK; sink.onAttackTime(Math.max(0, Math.min(delta, remaining))); execute(sink);
                    state = State.RECOVER; timer = definition.recoverTime();
                }
            }
            case RECOVER -> { timer -= delta; if (timer <= .000001f) { state = State.CHASE_OR_POSITION; repathTimer = 0; } }
            case ATTACK, DEAD -> {}
        }
    }
    private void track(Vector2 player) {
        Vector2 direction = new Vector2(player).sub(mob.getWorldPosition()); if (!direction.isZero(.00001f)) aim.set(direction).nor();
    }
    private void execute(EnemyAttackSink sink) {
        if (mob.isMelee()) sink.onMeleeStrike(mob, mob.getAttackPower(), mob.getBasicDamageType(), definition.attackRange());
        else sink.onSpawnProjectile(mob, mob.getWorldPosition(), new Vector2(aim),
                "lost_acolyte".equals(definition.id()) ? 6.5f : 8f, definition.attackRange(), projectileRadius(),
                mob.getAttackPower(), mob.getBasicDamageType());
    }
    public float projectileRadius() { return "lost_acolyte".equals(definition.id()) ? .18f : mob.isMelee() ? 0 : .1f; }
    public State getState() { return state; }
    public Vector2 getLockedAimDir() { return new Vector2(aim); }
    public float getRemaining() { return Math.max(0, timer); }
    public float getTelegraphProgress() { return state == State.TELEGRAPH ? 1f - Math.max(0, timer) / definition.telegraphTime() : 0; }
}
