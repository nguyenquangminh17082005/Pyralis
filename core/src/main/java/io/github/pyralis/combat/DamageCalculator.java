package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;

/** Pure calculation. Random values come from the room so tests can replay exact hits. */
public final class DamageCalculator {
    private DamageCalculator() {}

    public static int calculateFinalDamage(CombatEntity attacker, CombatEntity target,
                                           float coefficient, DamageType type, double randomValue) {
        return calculateFinalResult(attacker, target, coefficient, type, randomValue).getFinalDamage();
    }

    public static int calculate(float rawDamage, float critRate, float critMultiplier,
                                CombatEntity target, DamageType type, double randomValue) {
        return calculateResult(rawDamage, critRate, critMultiplier, target, type, randomValue).getFinalDamage();
    }

    public static DamageResult calculateFinalResult(CombatEntity attacker, CombatEntity target,
                                                    float coefficient, DamageType type, double randomValue) {
        var stats = attacker.getEffectiveStats();
        return calculateResult(stats.getTotalAttackPower() * coefficient, stats.getTotalCritRate(),
                stats.getTotalCritMultiplier(), target, type, randomValue);
    }

    public static DamageResult calculateResult(float rawDamage, float critRate, float critMultiplier,
                                               CombatEntity target, DamageType type, double randomValue) {
        if (!Float.isFinite(rawDamage) || rawDamage < 0 || type == null || target == null
                || !Float.isFinite(critRate) || critRate < 0 || critRate > 1
                || !Float.isFinite(critMultiplier) || critMultiplier < 1
                || !Double.isFinite(randomValue) || randomValue < 0 || randomValue >= 1)
            throw new IllegalArgumentException("Invalid damage input");
        if (rawDamage == 0) return new DamageResult(0, false);
        var defense = target.getEffectiveStats();
        int armor = type == DamageType.PHYSICAL ? defense.getTotalArmor() : defense.getTotalMagicResist();
        boolean crit = randomValue < critRate;
        float beforeArmor = rawDamage * (crit ? critMultiplier : 1f);
        int finalDamage = Math.max(1, Math.round(beforeArmor * 100f / (100f + armor)));
        return new DamageResult(finalDamage, crit);
    }
}