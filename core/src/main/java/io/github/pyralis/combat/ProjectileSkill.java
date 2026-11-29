package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import java.util.Objects;

/** Stateless skill facade; the room owns cooldown, validation, damage and pool. */
public final class ProjectileSkill implements Skill {
    private final CombatEntity caster;
    private static final SkillDefinition DEFINITION = SkillDefinition.PRIMORDIAL_FLAME;
    public ProjectileSkill(CombatEntity caster) { this.caster = Objects.requireNonNull(caster); }
    public float damageCoefficient() { return DEFINITION.coefficient * caster.getSkillDamageMultiplier(); }
    @Override public Object getPreview(CombatContext context, Position direction) {
        return new float[]{DEFINITION.range, DEFINITION.coneDegrees > 0 ? DEFINITION.coneDegrees : DEFINITION.radius};
    }
    @Override public ActionResult tryCast(CombatContext context, Position direction) {
        return context.skill(caster, direction, DEFINITION);
    }
}
