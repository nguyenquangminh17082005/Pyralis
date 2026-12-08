package io.github.pyralis.combat;

/** In-memory handoff only. Checkpoint/Continue deliberately start with fresh timers. */
public record CombatCarryover(String characterId, float attack, float skill, float dash, float potion,
                              float staminaDelay, float hurtProtection, float manaFraction,
                              float staminaFraction, float facingX, float facingY) {
    public CombatCarryover {
        if (!"fighter".equals(characterId) && !"mage".equals(characterId)) throw new IllegalArgumentException("Invalid carryover class");
        for (float value : new float[]{attack, skill, dash, potion, staminaDelay, hurtProtection, manaFraction, staminaFraction})
            if (!Float.isFinite(value) || value < 0) throw new IllegalArgumentException("Invalid carryover timer");
        if (manaFraction >= 1 || staminaFraction >= 1 || !Float.isFinite(facingX) || !Float.isFinite(facingY)
                || facingX * facingX + facingY * facingY < .00001f) throw new IllegalArgumentException("Invalid carryover state");
    }
}
