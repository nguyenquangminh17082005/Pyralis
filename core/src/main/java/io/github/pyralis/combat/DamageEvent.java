package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;

/** Accepted hit; projectile damage captures the attacker's stats when launched. */
public final class DamageEvent {
    private final long attackerId, targetId, attackId;
    private final float coefficient, rawDamage, critRate, critMultiplier, timestamp;
    private final DamageType type;
    public DamageEvent(long attackerId, long targetId, float coefficient, DamageType type, float timestamp) {
        this(attackerId, targetId, 0, coefficient, Float.NaN, 0, 1, type, timestamp);
    }
    private DamageEvent(long attackerId, long targetId, long attackId, float coefficient, float rawDamage,
                        float critRate, float critMultiplier, DamageType type, float timestamp) {
        this.attackerId = attackerId; this.targetId = targetId; this.attackId = attackId;
        this.coefficient = coefficient; this.rawDamage = rawDamage; this.critRate = critRate;
        this.critMultiplier = critMultiplier; this.type = type; this.timestamp = timestamp;
    }
    public static DamageEvent snapshot(CombatEntity attacker, long targetId, long attackId,
                                       float coefficient, DamageType type, float timestamp) {
        var stats = attacker.getEffectiveStats();
        return fixed(attacker.getId(), targetId, attackId, stats.getTotalAttackPower() * coefficient,
                stats.getTotalCritRate(), stats.getTotalCritMultiplier(), type, timestamp);
    }
    public static DamageEvent fixed(long owner, long target, long attack, float raw, float critRate,
                                    float critMultiplier, DamageType type, float timestamp) {
        return new DamageEvent(owner, target, attack, 0, raw, critRate, critMultiplier, type, timestamp);
    }
    public long getAttackerId() { return attackerId; }
    public long getTargetId() { return targetId; }
    public long getAttackId() { return attackId; }
    public float getDamageCoefficient() { return coefficient; }
    public float rawDamage() { return rawDamage; }
    public float critRate() { return critRate; }
    public float critMultiplier() { return critMultiplier; }
    public DamageType getDamageType() { return type; }
    public float getTimestamp() { return timestamp; }
}
