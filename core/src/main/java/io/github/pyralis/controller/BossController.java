package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.world.NavigationMap;

/** Sequential patterns; no summons, independent skill timers, or hidden damage from animation. */
public final class BossController {
    public enum BossState { TELEGRAPH, ATTACK, RECOVER, DEAD }
    private final EnemyCombatEntity boss;
    private BossState state = BossState.TELEGRAPH;
    private boolean phase2, dashHit;
    private int patternIndex;
    private float timer = .7f, telegraphLength = .7f, dashRemaining;
    private final Vector2 aim = new Vector2(1,0);
    public BossController(EnemyCombatEntity boss) { this.boss = boss; boss.setProvoked(true); }
    public void update(float delta, Vector2 player, NavigationMap map, EnemyAttackSink sink) {
        if (!boss.isAlive()) { state = BossState.DEAD; dashRemaining = 0; return; }
        if (!phase2 && boss.getHp() * 2 <= boss.getMaxHp()) phase2 = true;
        if (delta <= 0) return;
        switch(state) {
            case TELEGRAPH -> {
                Vector2 direction = new Vector2(player).sub(boss.getWorldPosition()); if (!direction.isZero(.00001f)) aim.set(direction).nor();
                float remaining = timer; timer -= delta;
                if (timer <= .000001f) {
                    state = BossState.ATTACK; float offset = Math.max(0, Math.min(delta,remaining)); sink.onAttackTime(offset);
                    if (getPattern().kind() == BossPattern.Kind.DASH) {
                        dashRemaining = .4f; dashHit = false;
                        if (delta > offset) updateDash(delta - offset, offset, player, map, sink);
                    } else { getPattern().fire(boss,aim,sink); recover(); }
                }
            }
            case ATTACK -> updateDash(delta,0,player,map,sink);
            case RECOVER -> {
                timer -= delta;
                if (timer <= .000001f) {
                    patternIndex = (patternIndex + 1) % ("old_king".equals(boss.getDefinitionId()) ? 3 : 2);
                    state = BossState.TELEGRAPH; timer = getTelegraphDuration(); telegraphLength = timer;
                }
            }
            case DEAD -> {}
        }
    }
    private void updateDash(float delta, float offset, Vector2 player, NavigationMap map, EnemyAttackSink sink) {
        float duration = Math.min(delta, dashRemaining); dashRemaining = Math.max(0,dashRemaining-duration);
        int steps = Math.max(1,(int)Math.ceil(12.5f * duration / .1f)); float sub = duration / steps;
        for (int i=0;i<steps;i++) {
            var position = boss.getWorldPosition(); float x = position.x + aim.x * 12.5f * sub, y = position.y + aim.y * 12.5f * sub;
            if (!map.canFitAt(x,y,boss.getHitboxSize())) { recover(); return; }
            boss.setWorldPosition(x,y);
            float half = boss.getHitboxSize() * .5f + .3f;
            if (!dashHit && Math.abs(x-player.x) <= half && Math.abs(y-player.y) <= half) {
                dashHit = true; sink.onAttackTime(offset + (i+1)*sub); sink.onDashImpact(boss,getPattern().damage(),DamageType.PHYSICAL);
            }
        }
        if (dashRemaining <= .000001f) recover();
    }
    private void recover() { state = BossState.RECOVER; dashRemaining = 0; timer = getRecoverDuration(); }
    public float getTelegraphDuration() { return phase2 ? .55f : .7f; }
    public float getRecoverDuration() { return phase2 ? .7f : .9f; }
    public boolean isPhase2() { return phase2; }
    public BossState getState() { return state; }
    public int getPatternIndex() { return patternIndex; }
    public BossPattern getPattern() { return BossPattern.of(boss.getDefinitionId(),patternIndex); }
    public Vector2 getLockedAimDir() { return new Vector2(aim); }
    public float getRemaining() { return Math.max(0,timer); }
    public float getTelegraphProgress() { return state == BossState.TELEGRAPH ? 1f - Math.max(0,timer) / telegraphLength : 0; }
}
