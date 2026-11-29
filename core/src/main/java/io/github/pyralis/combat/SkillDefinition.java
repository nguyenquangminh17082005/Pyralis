package io.github.pyralis.combat;

/** SPEC 7.1 + Phase 3 B3.2 trial: metadata shared by execution, previews and the HUD. */
public enum SkillDefinition {
    ASH_CLEAVE(14, 5f, 2.2f, 90f, 0f, 0f, 1.8f, DamageType.PHYSICAL),
    PRIMORDIAL_FLAME(24, 4f, 9f, 0f, .18f, 12f, 2f, DamageType.MAGICAL);

    public final int mana;
    public final float cooldown, range, coneDegrees, radius, speed, coefficient;
    public final DamageType type;

    SkillDefinition(int mana, float cooldown, float range, float coneDegrees, float radius,
                    float speed, float coefficient, DamageType type) {
        this.mana = mana;
        this.cooldown = cooldown;
        this.range = range;
        this.coneDegrees = coneDegrees;
        this.radius = radius;
        this.speed = speed;
        this.coefficient = coefficient;
        this.type = type;
    }
}