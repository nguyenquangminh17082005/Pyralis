package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Entity;
import io.github.pyralis.model.Position;

/** A command boundary supplied by the room, never by a UI widget. */
public final class CombatContext {
    public interface Actions {
        ActionResult basic(CombatEntity attacker, Entity target, boolean ranged);
        ActionResult skill(CombatEntity caster, Position direction, SkillDefinition definition);
    }
    private final float simulationTime;
    private final Actions actions;
    public CombatContext(float simulationTime) { this(simulationTime, null); }
    public CombatContext(float simulationTime, Actions actions) {
        this.simulationTime = simulationTime; this.actions = actions;
    }
    public float getSimulationTime() { return simulationTime; }
    public ActionResult basic(CombatEntity actor, Entity target, boolean ranged) {
        return actions == null ? ActionResult.BLOCKED : actions.basic(actor, target, ranged);
    }
    public ActionResult skill(CombatEntity caster, Position direction, SkillDefinition definition) {
        return actions == null ? ActionResult.BLOCKED : actions.skill(caster, direction, definition);
    }
}
