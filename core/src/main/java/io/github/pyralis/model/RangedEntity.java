package io.github.pyralis.model;

public class RangedEntity extends CombatEntity {
    public RangedEntity(
            long id, String definitionId, String name, EnemyRole role,
            int maxHp, int attackPower, DamageType basicDamageType,
            int armor, int magicResist, float moveSpeed, float attackRange,
            float hitboxSize, float x, float y
    ) {
        super(id, definitionId, name, role, maxHp, attackPower, basicDamageType,
                armor, magicResist, moveSpeed, attackRange, hitboxSize, x, y);
    }

    @Override
    public boolean isMelee() {
        return false;
    }
}