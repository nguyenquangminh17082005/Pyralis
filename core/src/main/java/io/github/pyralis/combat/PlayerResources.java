package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;

/** Accumulates sub-point regeneration; full bars never bank unused regeneration. */
final class PlayerResources {
    private final CombatEntity player;
    private double manaFraction, staminaFraction;
    private float staminaRegenAt;
    PlayerResources(CombatEntity player) { this.player = player; }
    void update(float start, float end) {
        var stats = player.getEffectiveStats(); var vitals = player.getVitals(); var base = player.getBaseStats();
        if (vitals.getMana() >= base.getMaxMana()) manaFraction = 0;
        else {
            manaFraction += stats.getTotalRecoveryMana() * (double)(end - start);
            int gain = (int)Math.floor(manaFraction + .000001); manaFraction = Math.max(0, manaFraction - gain);
            vitals.modifyMana(gain, base.getMaxMana());
            if (vitals.getMana() >= base.getMaxMana()) manaFraction = 0;
        }
        if (vitals.getStamina() >= base.getMaxSta()) staminaFraction = 0;
        else {
            staminaFraction += stats.getTotalRecoveryStamina() * (double)Math.max(0, end - Math.max(start, staminaRegenAt));
            int gain = (int)Math.floor(staminaFraction + .000001); staminaFraction = Math.max(0, staminaFraction - gain);
            vitals.modifyStamina(gain, base.getMaxSta());
            if (vitals.getStamina() >= base.getMaxSta()) staminaFraction = 0;
        }
    }
    void discardFullFractions() {
        if (player.getVitals().getMana() >= player.getBaseStats().getMaxMana()) manaFraction = 0;
        if (player.getVitals().getStamina() >= player.getBaseStats().getMaxSta()) staminaFraction = 0;
    }
    void staminaSpent(float time) { staminaRegenAt = time + 1f; }
    float delayRemaining(float time) { return Math.max(0, staminaRegenAt - time); }
    float manaFraction() { return (float)Math.min(.999999, manaFraction); }
    float staminaFraction() { return (float)Math.min(.999999, staminaFraction); }
    void restore(CombatCarryover snapshot) {
        manaFraction = snapshot.manaFraction(); staminaFraction = snapshot.staminaFraction(); staminaRegenAt = snapshot.staminaDelay();
    }
}
