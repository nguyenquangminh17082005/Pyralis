package io.github.pyralis.model;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.ActionResult;
import io.github.pyralis.combat.CombatContext;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.combat.DamageType;
import java.util.Objects;
import java.util.function.LongConsumer;

/** Enemy-specific combat data on top of the single shared combat entity model. */
public abstract class EnemyCombatEntity extends CombatEntity {
    private final EnemyDefinition definition;
    private boolean provoked;

    protected EnemyCombatEntity(long id, EnemyDefinition definition, int maxHp, int attackPower,
                                float x, float y) {
        super(id, new Position(x, y), new Bounds(definition.hitboxSize(), definition.hitboxSize()),
                createStats(definition, maxHp, attackPower),
                new Vitals(maxHp, maxHp, 0, 0, 0, 0), createEquipment(definition), Team.ENEMY);
        this.definition = Objects.requireNonNull(definition, "definition");
    }

    private static Stats createStats(EnemyDefinition definition, int maxHp, int attackPower) {
        return new Stats(maxHp, 0, 0, attackPower,
                definition.basicDamageType() == DamageType.PHYSICAL,
                definition.moveSpeed(), 1f, definition.attackRange(),
                0, 0, 0f, 1f, 0, 0);
    }

    private static Equipment createEquipment(EnemyDefinition definition) {
        Equipment equipment = new Equipment();
        equipment.equipArmor(definition.armor(), definition.magicResist());
        return equipment;
    }

    @Override
    public final ActionResult tryBasicAttack(CombatContext context, Entity target) {
        return ActionResult.OUT_OF_RANGE;
    }

    @Override
    public void receiveDamage(DamageResult result) {
        if (result != null && result.getFinalDamage() > 0 && isAlive()) {
            provoked = true;
        }
        super.receiveDamage(result);
    }

    /** Compatibility adapter for C's old callback signature while rooms migrate to the shared listener. */
    public void receiveDamage(int finalDamage, LongConsumer onDeathCallback) {
        boolean wasAlive = isAlive();
        receiveDamage(new DamageResult(finalDamage));
        if (wasAlive && !isAlive() && onDeathCallback != null) {
            onDeathCallback.accept(getId());
        }
    }

    public final boolean isAlive() { return !getVitals().isDead(); }
    public final String getDefinitionId() { return definition.id(); }
    public final String getName() { return definition.displayName(); }
    public final EnemyRole getRole() { return definition.role(); }
    public final int getHp() { return getVitals().getHp(); }
    public final int getMaxHp() { return getBaseStats().getMaxHp(); }
    public final int getAttackPower() { return getEffectiveStats().getTotalAttackPower(); }
    public final DamageType getBasicDamageType() { return definition.basicDamageType(); }
    public final int getArmor() { return getEffectiveStats().getTotalArmor(); }
    public final int getMagicResist() { return getEffectiveStats().getTotalMagicResist(); }
    public final float getMoveSpeed() { return definition.moveSpeed(); }
    public final float getAttackRange() { return definition.attackRange(); }
    public final float getHitboxSize() { return definition.hitboxSize(); }
    public final boolean isProvoked() { return provoked; }
    public final void setProvoked(boolean provoked) { this.provoked = provoked; }

    /** A copy for AI calculations; update world coordinates through {@link #setWorldPosition(float, float)}. */
    public final Vector2 getWorldPosition() {
        return new Vector2(getPosition().getX(), getPosition().getY());
    }

    public final void setWorldPosition(float x, float y) {
        getPosition().setX(x);
        getPosition().setY(y);
    }

    public abstract boolean isMelee();
}
