package io.github.pyralis.combat;

public class DamageResult {
    private final int finalDamage;
    private final boolean crit;

    public DamageResult(int finalDamage) {
        this(finalDamage, false);
    }

    public DamageResult(int finalDamage, boolean crit) {
        this.finalDamage = finalDamage;
        this.crit = crit;
    }

    public int getFinalDamage() {
        return finalDamage;
    }

    public boolean isCrit() {
        return crit;
    }
}