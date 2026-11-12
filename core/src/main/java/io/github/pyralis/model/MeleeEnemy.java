package io.github.pyralis.model;

public final class MeleeEnemy extends EnemyCombatEntity {
    public MeleeEnemy(long id, EnemyDefinition definition, int maxHp, int attackPower, float x, float y) {
        super(id, definition, maxHp, attackPower, x, y);
    }

    @Override
    public boolean isMelee() {
        return true;
    }
}
