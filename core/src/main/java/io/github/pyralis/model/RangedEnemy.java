package io.github.pyralis.model;

public final class RangedEnemy extends EnemyCombatEntity {
    public RangedEnemy(long id, EnemyDefinition definition, int maxHp, int attackPower, float x, float y) {
        super(id, definition, maxHp, attackPower, x, y);
    }

    @Override
    public boolean isMelee() {
        return false;
    }
}
