package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.MeleeEntity;
import io.github.pyralis.world.CollisionWorld;

/** Resource/dash/protection timers for the one player, all on active combat time. */
final class PlayerSurvival {
    private final CombatEntity player;
    private final PlayerDash dash;
    private final PlayerResources resources;
    private final PlayerProtection protection = new PlayerProtection();
    private float nextPotionAt;
    PlayerSurvival(CombatEntity player, CollisionWorld collision) {
        this.player = player; dash = new PlayerDash(player, collision); resources = new PlayerResources(player);
    }
    ActionResult startDash(Vector2 movement, float time) {
        ActionResult result = dash.start(movement, time);
        if (result == ActionResult.SUCCESS) {
            player.getVitals().modifyStamina(-25, player.getBaseStats().getMaxSta()); resources.staminaSpent(time);
        }
        return result;
    }
    void move(Vector2 direction, float time, float delta) { dash.move(direction, player.getEffectiveStats().getTotalRunSpeed(), time, delta); }
    void update(float start, float end) { resources.update(start, end); }
    void face(Vector2 direction) { dash.face(direction); }
    Vector2 facing() { return dash.facing(); }
    boolean dashing(float time) { return dash.active(time); }
    boolean invulnerable(float time) { return dash.protects(time) || protection.protects(time); }
    boolean allowHit(DamageEvent hit, CombatEntity target) { return target != player || !invulnerable(hit.getTimestamp()); }
    void onHit(DamageEvent hit) { if (hit.getTargetId() == player.getId()) protection.onHit(hit.getTimestamp()); }
    boolean potionReady(float time) { return !dashing(time) && time + .000001f >= nextPotionAt; }
    void potionUsed(float time) { nextPotionAt = time + 1f; resources.discardFullFractions(); }
    float dashRemaining(float time) { return dash.remaining(time); }
    float potionRemaining(float time) { return Math.max(0, nextPotionAt - time); }
    void stop(float time) { dash.stop(time); }
    String characterId() { return player instanceof MeleeEntity ? "fighter" : "mage"; }
    CombatCarryover snapshot(float time, float basic, float skill) {
        var facing = dash.facing();
        return new CombatCarryover(characterId(), basic, skill, dash.remaining(time), potionRemaining(time),
                resources.delayRemaining(time), protection.remaining(time), resources.manaFraction(), resources.staminaFraction(), facing.x, facing.y);
    }
    void restore(CombatCarryover state) {
        if (!state.characterId().equals(characterId())) throw new IllegalArgumentException("Carryover class mismatch");
        dash.restore(state); resources.restore(state); protection.restore(state.hurtProtection()); nextPotionAt = state.potion();
    }
}
