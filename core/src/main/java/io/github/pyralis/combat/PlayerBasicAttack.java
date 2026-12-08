package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.world.CollisionWorld;
import java.util.Map;

/** A click starts one wind-up; no auto-follow, repeat, or deferred cooldown request. */
final class PlayerBasicAttack {
    private final CombatEntity player;
    private final CollisionWorld collision;
    private final Map<Long, CombatEntity> entities;
    private final CombatSystem damage;
    private final RoomProjectiles projectiles;
    private long targetId, attackId;
    private float impactAt, nextAttackAt;
    private boolean pending, ranged;
    PlayerBasicAttack(CombatEntity player, CollisionWorld collision, Map<Long, CombatEntity> entities,
                      CombatSystem damage, RoomProjectiles projectiles) {
        this.player = player; this.collision = collision; this.entities = entities;
        this.damage = damage; this.projectiles = projectiles;
    }
    ActionResult begin(CombatEntity target, boolean ranged, float time, long attackId) {
        if (pending || time + .000001f < nextAttackAt) return ActionResult.ON_COOLDOWN;
        if (!CombatGeometry.inRange(player, target, player.getEffectiveStats().getTotalAttackRange())) return ActionResult.OUT_OF_RANGE;
        if (collision.castSegment(CombatGeometry.point(player), CombatGeometry.point(target), ranged ? .1f : 0).isPresent()) return ActionResult.BLOCKED;
        if (ranged && !projectiles.canSpawn()) return ActionResult.BLOCKED;
        this.ranged = ranged; this.attackId = attackId; targetId = target.getId(); pending = true;
        impactAt = time + (ranged ? .12f : .10f);
        nextAttackAt = time + 1f / Math.max(.01f, Math.min(5f, player.getEffectiveStats().getTotalAttackSpeed()));
        return ActionResult.SUCCESS;
    }
    /** Returns true only when a ranged shot was actually spawned. */
    boolean update(float time) {
        if (!pending || time + .000001f < impactAt) return false;
        pending = false; CombatEntity target = entities.get(targetId);
        if (target == null || target.getVitals().isDead() || player.getVitals().isDead()) return false;
        DamageType type = player.getBaseStats().isFlagTypeAttack() ? DamageType.PHYSICAL : DamageType.MAGICAL;
        if (ranged) {
            var direction = CombatGeometry.point(target).sub(CombatGeometry.point(player));
            if (direction.isZero(.00001f)) direction.set(1, 0);
            return projectiles.launch(player, attackId, direction.nor(), 10f, .1f,
                    player.getEffectiveStats().getTotalAttackRange(), 1f, type, impactAt, false);
        }
        if (CombatGeometry.inRange(player, target, player.getEffectiveStats().getTotalAttackRange())
                && collision.castSegment(CombatGeometry.point(player), CombatGeometry.point(target), 0).isEmpty())
            damage.queueDamage(DamageEvent.snapshot(player, targetId, attackId, 1f, type, impactAt));
        return false;
    }
    float remaining(float time) { return Math.max(0, nextAttackAt - time); }
    void restore(float remaining) { nextAttackAt = remaining; pending = false; }
    void cancel() { pending = false; }
}
