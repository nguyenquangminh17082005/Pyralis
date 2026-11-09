package io.github.pyralis.model;

import com.badlogic.gdx.math.Vector2;
import java.util.function.LongConsumer;

public abstract class CombatEntity {
    private final long id;
    private final String definitionId;
    private final String name;
    private final EnemyRole role;
    private final int maxHp;
    private int hp;
    private final int attackPower;
    private final DamageType basicDamageType;
    private final int armor;
    private final int magicResist;
    private final float moveSpeed;
    private final float attackRange;
    private final float hitboxSize;
    private final Vector2 position;

    private boolean provoked = false;
    private boolean deathEventFired = false;

    protected CombatEntity(
            long id,
            String definitionId,
            String name,
            EnemyRole role,
            int maxHp,
            int attackPower,
            DamageType basicDamageType,
            int armor,
            int magicResist,
            float moveSpeed,
            float attackRange,
            float hitboxSize,
            float x,
            float y
    ) {
        this.id = id;
        this.definitionId = definitionId;
        this.name = name;
        this.role = role;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.attackPower = attackPower;
        this.basicDamageType = basicDamageType;
        this.armor = armor;
        this.magicResist = magicResist;
        this.moveSpeed = moveSpeed;
        this.attackRange = attackRange;
        this.hitboxSize = hitboxSize;
        this.position = new Vector2(x, y);
    }

    public abstract boolean isMelee();

    /**
     * Trừ HP và bảo đảm chỉ phát sự kiện chết đúng 1 lần (Mục 6.2 & 8.3).
     */
    public void receiveDamage(int finalDamage, LongConsumer onDeathCallback) {
        if (finalDamage <= 0 || !isAlive()) {
            return;
        }
        this.provoked = true; // Bị đánh lập tức kích hoạt truy đuổi (Mục 4.4)
        this.hp = Math.max(0, this.hp - finalDamage);
        if (this.hp == 0 && !deathEventFired) {
            this.deathEventFired = true;
            if (onDeathCallback != null) {
                onDeathCallback.accept(this.id);
            }
        }
    }

    public boolean isAlive() { return hp > 0; }
    public long getId() { return id; }
    public String getDefinitionId() { return definitionId; }
    public String getName() { return name; }
    public EnemyRole getRole() { return role; }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public int getAttackPower() { return attackPower; }
    public DamageType getBasicDamageType() { return basicDamageType; }
    public int getArmor() { return armor; }
    public int getMagicResist() { return magicResist; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getAttackRange() { return attackRange; }
    public float getHitboxSize() { return hitboxSize; }
    public Vector2 getPosition() { return position; }
    public boolean isProvoked() { return provoked; }
    public void setProvoked(boolean provoked) { this.provoked = provoked; }
}