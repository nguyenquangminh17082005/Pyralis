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

    private static final float REPATH_INTERVAL = .25f;
    private static final float RANGE_HYSTERESIS = .35f;
    private static final float RANGE_SETTLE_TIMEOUT = .35f;
    private static final float VANTAGE_ARRIVAL_RADIUS_SQ = .12f * .12f;
    private static final float VANTAGE_PLAYER_SHIFT_SQ = .5f * .5f;
    private static final float VANTAGE_STALL_LIMIT = .3f;
    private static final float VANTAGE_BACKOFF_DURATION = .75f;

    private final EnemyCombatEntity mob;
    private final EnemyDefinition definition;
    private final EnemyNavigation navigation;
    private State state = State.IDLE;
    private float timer, repathTimer;
    private boolean chasingIntoRange;
    private float rangeSettleTimer;
    private Vector2 vantageTile;
    private final Vector2 vantagePlayerAnchor = new Vector2();
    private float vantageStallTimer, vantageBackoffTimer;
    private final Vector2 aim = new Vector2(1, 0);

    public MobController(EnemyCombatEntity mob) {
        this.mob = mob;
        this.definition = EnemyDefinition.byId(mob.getDefinitionId());
        this.navigation = new EnemyNavigation(mob);
    }

    public void update(float delta, Vector2 player, List<EnemyCombatEntity> enemies, NavigationMap map, EnemyAttackSink sink) {
        if (!mob.isAlive()) {
            state = State.DEAD;
            clearMovementPlan();
            return;
        }
        if (delta <= 0) return;

        float distance = mob.getWorldPosition().dst(player);
        switch (state) {
            case IDLE -> {
                if (distance <= 8f || mob.isProvoked()) {
                    mob.setProvoked(true);
                    state = State.CHASE_OR_POSITION;
                    repathTimer = 0f;
                }
            }
            case CHASE_OR_POSITION -> {
                if (mob.isMelee()) {
                    updateMeleeChase(delta, distance, player, enemies, map);
                } else {
                    updateRangedChaseOrPosition(delta, distance, player, enemies, map);
                }
            }
            case TELEGRAPH -> {
                track(player);
                float remaining = timer;
                timer -= delta;
                if (timer <= .000001f) {
                    state = State.ATTACK;
                    sink.onAttackTime(Math.max(0, Math.min(delta, remaining)));
                    execute(sink);
                    state = State.RECOVER;
                    timer = definition.recoverTime();
                }
            }
            case RECOVER -> {
                timer -= delta;
                if (timer <= .000001f) {
                    state = State.CHASE_OR_POSITION;
                    repathTimer = 0f;
                }
            }
            case ATTACK, DEAD -> {}
        }
    }

    private void updateMeleeChase(float delta, float distance, Vector2 player, List<EnemyCombatEntity> enemies, NavigationMap map) {
        repathTimer -= delta;
        if (repathTimer <= .000001f) {
            repathTimer = REPATH_INTERVAL;
            routeTo(player, map);
        }
        if (distance <= definition.attackRange() && map.hasLineOfSight(mob.getWorldPosition(), player, projectileRadius())) {
            enterTelegraph(player);
        } else {
            navigation.move(delta, player, enemies, map);
        }
    }

    private void updateRangedChaseOrPosition(float delta, float distance, Vector2 player, List<EnemyCombatEntity> enemies, NavigationMap map) {
        if (vantageBackoffTimer > 0f) {
            vantageBackoffTimer = Math.max(0f, vantageBackoffTimer - delta);
        }

        Vector2 pos = mob.getWorldPosition();
        float maxRange = definition.attackRange();
        boolean inRange = distance <= maxRange;
        boolean hasLos = inRange && map.hasLineOfSight(pos, player, projectileRadius());

        if (!inRange) {
            chasingIntoRange = true;
            rangeSettleTimer = 0f;
            clearVantage();
        } else if (hasLos) {
            float settledRange = Math.max(.5f, maxRange - RANGE_HYSTERESIS);
            if (!chasingIntoRange || distance <= settledRange) {
                enterTelegraph(player);
                return;
            }
            rangeSettleTimer += delta;
            if (rangeSettleTimer >= RANGE_SETTLE_TIMEOUT) {
                enterTelegraph(player);
                return;
            }
            clearVantage();
        } else {
            rangeSettleTimer = 0f;
            if (vantageTile != null) {
                boolean arrivedWithoutLos = vantageTile.dst2(pos) < VANTAGE_ARRIVAL_RADIUS_SQ;
                boolean playerShifted = vantagePlayerAnchor.dst2(player) >= VANTAGE_PLAYER_SHIFT_SQ;
                boolean tileStillValid = !arrivedWithoutLos
                        && vantageTile.dst(player) <= maxRange
                        && map.hasLineOfSight(vantageTile, player, projectileRadius());
                if (playerShifted || !tileStillValid) {
                    clearVantage();
                    repathTimer = 0f;
                }
            }
        }

        repathTimer -= delta;
        if (repathTimer <= .000001f) {
            repathTimer = REPATH_INTERVAL;
            if (inRange && !hasLos && vantageTile == null && vantageBackoffTimer <= 0f) {
                searchVantageTile(pos, player, map);
            }
            routeTo(vantageTile != null ? vantageTile : player, map);
        }

        Vector2 moveGoal = vantageTile != null ? vantageTile : player;
        Vector2 beforeMove = mob.getWorldPosition();
        navigation.move(delta, moveGoal, enemies, map);
        if (vantageTile != null) {
            if (mob.getWorldPosition().dst2(beforeMove) <= .000001f) {
                vantageStallTimer += delta;
                if (vantageStallTimer >= VANTAGE_STALL_LIMIT) {
                    clearVantage();
                    vantageBackoffTimer = VANTAGE_BACKOFF_DURATION;
                    repathTimer = 0f;
                }
            } else {
                vantageStallTimer = 0f;
            }
        }
    }

    private void routeTo(Vector2 goal, NavigationMap map) {
        Vector2 pos = mob.getWorldPosition();
        if (EnemyNavigation.canWalkStraight(pos, goal, mob.getHitboxSize(), map)
                && map.hasLineOfSight(pos, goal, mob.getHitboxSize() * .5f)) {
            navigation.clear();
        } else {
            navigation.route(goal, map);
        }
    }

    private void searchVantageTile(Vector2 pos, Vector2 player, NavigationMap map) {
        float preferredMax = Math.max(.5f, definition.attackRange() - RANGE_HYSTERESIS);
        Vector2 candidate = findValidVantageTile(pos, player, preferredMax, map);
        if (candidate == null) {
            candidate = findValidVantageTile(pos, player, definition.attackRange(), map);
        }
        if (candidate != null) {
            vantageTile = candidate;
            vantagePlayerAnchor.set(player);
            vantageStallTimer = 0f;
        }
    }

    private Vector2 findValidVantageTile(Vector2 pos, Vector2 player, float maxRange, NavigationMap map) {
        Vector2 tile = PathfindingBFS.findRangedPositionTile(pos, player, 0f, maxRange, mob.getHitboxSize(), map);
        if (tile == null) return null;
        if (tile.dst2(pos) < VANTAGE_ARRIVAL_RADIUS_SQ) return null;
        if (!map.canFitAt(tile.x, tile.y, mob.getHitboxSize())) return null;
        if (!map.hasLineOfSight(tile, player, projectileRadius())) return null;
        return tile;
    }

    private void enterTelegraph(Vector2 player) {
        track(player);
        state = State.TELEGRAPH;
        timer = definition.telegraphTime();
        clearMovementPlan();
    }

    private void clearMovementPlan() {
        chasingIntoRange = false;
        rangeSettleTimer = 0f;
        vantageBackoffTimer = 0f;
        clearVantage();
        navigation.clear();
    }

    private void clearVantage() {
        vantageTile = null;
        vantageStallTimer = 0f;
    }

    private void track(Vector2 player) {
        Vector2 direction = new Vector2(player).sub(mob.getWorldPosition());
        if (!direction.isZero(.00001f)) aim.set(direction).nor();
    }

    private void execute(EnemyAttackSink sink) {
        if (mob.isMelee()) {
            sink.onMeleeStrike(mob, mob.getAttackPower(), mob.getBasicDamageType(), definition.attackRange());
        } else {
            sink.onSpawnProjectile(mob, mob.getWorldPosition(), new Vector2(aim),
                    "lost_acolyte".equals(definition.id()) ? 6.5f : 8f, definition.attackRange(), projectileRadius(),
                    mob.getAttackPower(), mob.getBasicDamageType());
        }
    }

    public float projectileRadius() { return "lost_acolyte".equals(definition.id()) ? .18f : mob.isMelee() ? 0 : .1f; }
    public State getState() { return state; }
    public Vector2 getLockedAimDir() { return new Vector2(aim); }
    public float getRemaining() { return Math.max(0, timer); }
    public float getTelegraphProgress() { return state == State.TELEGRAPH ? 1f - Math.max(0, timer) / definition.telegraphTime() : 0; }
}