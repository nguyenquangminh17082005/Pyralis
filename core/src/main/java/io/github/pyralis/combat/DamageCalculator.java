package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;

/** Pure calculation. Random values come from the room so tests can replay exact hits. */
public final class DamageCalculator {
    private DamageCalculator() {}
    public static int calculateFinalDamage(CombatEntity attacker, CombatEntity target,
                                          float coefficient, DamageType type, double randomValue) {
        var stats = attacker.getEffectiveStats();
        return calculate(stats.getTotalAttackPower() * coefficient, stats.getTotalCritRate(),
                stats.getTotalCritMultiplier(), target, type, randomValue);
    }
    public static int calculate(float rawDamage, float critRate, float critMultiplier,
                                CombatEntity target, DamageType type, double randomValue) {
        if (!Float.isFinite(rawDamage) || rawDamage < 0 || type == null || target == null
                || !Float.isFinite(critRate) || critRate < 0 || critRate > 1
                || !Float.isFinite(critMultiplier) || critMultiplier < 1
                || !Double.isFinite(randomValue) || randomValue < 0 || randomValue >= 1)
            throw new IllegalArgumentException("Invalid damage input");
        if (rawDamage == 0) return 0;
        var defense = target.getEffectiveStats();
        int armor = type == DamageType.PHYSICAL ? defense.getTotalArmor() : defense.getTotalMagicResist();
        float beforeArmor = rawDamage * (randomValue < critRate ? critMultiplier : 1f);
        return Math.max(1, Math.round(beforeArmor * 100f / (100f + armor)));
    }
}
