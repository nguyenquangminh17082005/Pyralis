package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.world.NavigationMap;

/** Sequential patterns; no summons, independent skill timers, or hidden damage from animation. */
public final class BossController {
    public enum BossState { TELEGRAPH, ATTACK, RECOVER, DEAD }

    private static final float DASH_SPEED = 12.5f;
    private static final float DASH_DURATION = .4f;
    private static final float DASH_MAX_DISTANCE = DASH_SPEED * DASH_DURATION;
    private static final float MIN_IMMEDIATE_DASH_CLEARANCE = .65f;
    private static final float PREP_DASH_CLEARANCE = 1.5f;
    private static final float MIN_TELEGRAPH_AIM_CLEARANCE = .5f;
    private static final float REPOSITION_MIN_SPEED = 3.2f;
    private static final float REPOSITION_ARRIVAL_RADIUS = .2f;
    private static final float REPOSITION_STUCK_LIMIT = .2f;

    private final EnemyCombatEntity boss;
    private final EnemyNavigation navigation;
    private BossState state = BossState.TELEGRAPH;
    private boolean phase2, dashHit, repositioning;
    private int patternIndex;
    private float timer = .7f, telegraphLength = .7f, dashRemaining;
    private float repositionTimer, stuckTimer;
    private Vector2 prepTarget;
    private final Vector2 aim = new Vector2(1, 0);

    public BossController(EnemyCombatEntity boss) {
        this.boss = boss;
        this.navigation = new EnemyNavigation(boss);
        boss.setProvoked(true);
    }

    public void update(float delta, Vector2 player, NavigationMap map, EnemyAttackSink sink) {
        if (!boss.isAlive()) {
            state = BossState.DEAD;
            dashRemaining = 0;
            clearReposition();
            return;
        }
        if (!phase2 && boss.getHp() * 2 <= boss.getMaxHp()) phase2 = true;
        if (delta <= 0) return;

        switch (state) {
            case TELEGRAPH -> {
                Vector2 direction = new Vector2(player).sub(boss.getWorldPosition());
                if (!direction.isZero(.00001f)) {
                    direction.nor();
                    // Giữ tracking bình thường khi còn khoảng lao hợp lệ; không bẻ hướng đâm thẳng vào tường ở cự ly 0
                    if (getPattern().kind() != BossPattern.Kind.DASH
                            || EnemyNavigation.dashClearance(boss.getWorldPosition(), direction,
                            boss.getHitboxSize(), map, MIN_TELEGRAPH_AIM_CLEARANCE) >= MIN_TELEGRAPH_AIM_CLEARANCE) {
                        aim.set(direction);
                    }
                }
                float remaining = timer;
                timer -= delta;
                if (timer <= .000001f) {
                    state = BossState.ATTACK;
                    float offset = Math.max(0, Math.min(delta, remaining));
                    sink.onAttackTime(offset);
                    if (getPattern().kind() == BossPattern.Kind.DASH) {
                        dashRemaining = DASH_DURATION;
                        dashHit = false;
                        if (delta > offset) updateDash(delta - offset, offset, player, map, sink);
                    } else {
                        getPattern().fire(boss, aim, sink);
                        recover();
                    }
                }
            }
            case ATTACK -> updateDash(delta, 0, player, map, sink);
            case RECOVER -> {
                if (repositioning) {
                    updateReposition(delta, player, map);
                    return;
                }
                timer -= delta;
                if (timer <= .000001f) {
                    patternIndex = (patternIndex + 1) % getPatternCount();
                    if (getPattern().kind() == BossPattern.Kind.DASH) {
                        tryStartDashOrReposition(player, map);
                    } else {
                        startTelegraph(new Vector2(player).sub(boss.getWorldPosition()));
                    }
                }
            }
            case DEAD -> {}
        }
    }

    private void tryStartDashOrReposition(Vector2 player, NavigationMap map) {
        Vector2 pos = boss.getWorldPosition();
        Vector2 toPlayer = new Vector2(player).sub(pos);
        float clearance = EnemyNavigation.dashClearance(pos, toPlayer, boss.getHitboxSize(), map, DASH_MAX_DISTANCE);
        if (clearance >= MIN_IMMEDIATE_DASH_CLEARANCE) {
            startTelegraph(toPlayer);
            return;
        }

        Vector2 prep = EnemyNavigation.findDashPrepPoint(
                pos, player, boss.getHitboxSize(), map, PREP_DASH_CLEARANCE);
        if (prep != null) {
            prepTarget = prep;
            repositioning = true;
            repositionTimer = getRepositionTimeout();
            stuckTimer = 0f;
            if (EnemyNavigation.canWalkStraight(pos, prepTarget, boss.getHitboxSize(), map)) {
                navigation.clear();
            } else {
                navigation.route(prepTarget, map);
            }
            return;
        }

        fallbackFromBlockedDash(pos, toPlayer, map);
    }

    private void updateReposition(float delta, Vector2 player, NavigationMap map) {
        repositionTimer -= delta;
        boolean moved = navigation.moveTowards(delta, prepTarget, map, REPOSITION_MIN_SPEED);
        if (moved) stuckTimer = 0f;
        else stuckTimer += delta;

        Vector2 pos = boss.getWorldPosition();
        boolean arrived = prepTarget == null || pos.dst2(prepTarget) <= REPOSITION_ARRIVAL_RADIUS * REPOSITION_ARRIVAL_RADIUS;
        if (arrived || repositionTimer <= .000001f || stuckTimer >= REPOSITION_STUCK_LIMIT) {
            clearReposition();
            Vector2 toPlayer = new Vector2(player).sub(pos);
            float clearance = EnemyNavigation.dashClearance(pos, toPlayer, boss.getHitboxSize(), map, DASH_MAX_DISTANCE);
            if (clearance >= MIN_IMMEDIATE_DASH_CLEARANCE) {
                startTelegraph(toPlayer);
            } else {
                fallbackFromBlockedDash(pos, toPlayer, map);
            }
        }
    }

    private void fallbackFromBlockedDash(Vector2 pos, Vector2 toPlayer, NavigationMap map) {
        // Thử lao dọc theo trục song song tường về phía người chơi nếu trục đó đủ khoảng trống
        Vector2 bestTangent = null;
        float bestClearance = MIN_IMMEDIATE_DASH_CLEARANCE;
        Vector2[] tangents = {
                new Vector2(Math.signum(toPlayer.x), 0f),
                new Vector2(0f, Math.signum(toPlayer.y))
        };
        for (Vector2 candidate : tangents) {
            if (candidate.isZero(.00001f)) continue;
            float c = EnemyNavigation.dashClearance(pos, candidate, boss.getHitboxSize(), map, DASH_MAX_DISTANCE);
            if (c >= bestClearance) {
                bestClearance = c;
                bestTangent = candidate;
            }
        }
        if (bestTangent != null) {
            startTelegraph(bestTangent);
            return;
        }

        // Đường lui cuối: chuyển sang chiêu không lao của boss thay vì lao vô dụng vào tường
        int count = getPatternCount();
        for (int offset = 1; offset < count; offset++) {
            int nextIndex = (patternIndex + offset) % count;
            if (BossPattern.of(boss.getDefinitionId(), nextIndex).kind() != BossPattern.Kind.DASH) {
                patternIndex = nextIndex;
                startTelegraph(toPlayer);
                return;
            }
        }
        recover();
    }

    private void startTelegraph(Vector2 preferredAim) {
        state = BossState.TELEGRAPH;
        timer = getTelegraphDuration();
        telegraphLength = timer;
        if (preferredAim != null && !preferredAim.isZero(.00001f)) {
            aim.set(preferredAim).nor();
        }
    }

    private void updateDash(float delta, float offset, Vector2 player, NavigationMap map, EnemyAttackSink sink) {
        float duration = Math.min(delta, dashRemaining);
        dashRemaining = Math.max(0, dashRemaining - duration);
        int steps = Math.max(1, (int) Math.ceil(DASH_SPEED * duration / .1f));
        float sub = duration / steps;
        for (int i = 0; i < steps; i++) {
            var position = boss.getWorldPosition();
            float x = position.x + aim.x * DASH_SPEED * sub;
            float y = position.y + aim.y * DASH_SPEED * sub;
            if (!map.canFitAt(x, y, boss.getHitboxSize())) {
                recover();
                return;
            }
            boss.setWorldPosition(x, y);
            float half = boss.getHitboxSize() * .5f + .3f;
            if (!dashHit && Math.abs(x - player.x) <= half && Math.abs(y - player.y) <= half) {
                dashHit = true;
                sink.onAttackTime(offset + (i + 1) * sub);
                sink.onDashImpact(boss, getPattern().damage(), DamageType.PHYSICAL);
            }
        }
        if (dashRemaining <= .000001f) recover();
    }

    private void recover() {
        state = BossState.RECOVER;
        dashRemaining = 0;
        clearReposition();
        timer = getRecoverDuration();
    }

    private void clearReposition() {
        repositioning = false;
        prepTarget = null;
        repositionTimer = 0f;
        stuckTimer = 0f;
        navigation.clear();
    }

    private int getPatternCount() { return "old_king".equals(boss.getDefinitionId()) ? 3 : 2; }
    private float getRepositionTimeout() { return phase2 ? 1.0f : 1.2f; }

    public float getTelegraphDuration() { return phase2 ? .55f : .7f; }
    public float getRecoverDuration() { return phase2 ? .7f : .9f; }
    public boolean isPhase2() { return phase2; }
    public boolean isRepositioning() { return repositioning; }
    public BossState getState() { return state; }
    public int getPatternIndex() { return patternIndex; }
    public BossPattern getPattern() { return BossPattern.of(boss.getDefinitionId(), patternIndex); }
    public Vector2 getLockedAimDir() { return new Vector2(aim); }
    public float getRemaining() { return Math.max(0, repositioning ? repositionTimer : timer); }
    public float getTelegraphProgress() { return state == BossState.TELEGRAPH ? 1f - Math.max(0, timer) / telegraphLength : 0; }
}