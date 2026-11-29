package io.github.pyralis.model;

import io.github.pyralis.combat.ActionResult;
import io.github.pyralis.combat.CombatContext;

public abstract class MeleeEntity extends CombatEntity {
    public MeleeEntity(long id, Position position, Bounds hitbox, Stats stats,
                Vitals vitals, Equipment equipment, Team team) {
        super(id, position, hitbox, stats, vitals, equipment, team);
    }
    @Override public ActionResult tryBasicAttack(CombatContext context, Entity target) {
        return context.basic(this, target, false);
    }
}
