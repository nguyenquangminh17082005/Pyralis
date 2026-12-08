package io.github.pyralis.data; // hoac pyralis.persistence.dto tuy cau truc thu muc cua nhom

public class CharacterDefinition {

    // cac thuoc tinh doc truc tiep tu file json
    private String id;
    private int maxHp;
    private int maxMana;
    private int maxStamina;
    private int baseAttackPower;
    private float runSpeed;
    private float attackSpeed;
    private float attackRange;
    private int armor;
    private int magicResist;
    private float critRate;
    private float critMultiplier;
    private int manaRegen;
    private int staminaRegen;
    private String defaultWeaponId;
    private String skillId;

    // --- GETTERS & SETTERS ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(int maxHp) {
        this.maxHp = maxHp;
    }

    public int getMaxMana() {
        return maxMana;
    }

    public void setMaxMana(int maxMana) {
        this.maxMana = maxMana;
    }

    public int getMaxStamina() {
        return maxStamina;
    }

    public void setMaxStamina(int maxStamina) {
        this.maxStamina = maxStamina;
    }

    public int getBaseAttackPower() {
        return baseAttackPower;
    }

    public void setBaseAttackPower(int baseAttackPower) {
        this.baseAttackPower = baseAttackPower;
    }

    public float getRunSpeed() {
        return runSpeed;
    }

    public void setRunSpeed(float runSpeed) {
        this.runSpeed = runSpeed;
    }

    public float getAttackSpeed() {
        return attackSpeed;
    }

    public void setAttackSpeed(float attackSpeed) {
        this.attackSpeed = attackSpeed;
    }

    public float getAttackRange() {
        return attackRange;
    }

    public void setAttackRange(float attackRange) {
        this.attackRange = attackRange;
    }

    public int getArmor() {
        return armor;
    }

    public void setArmor(int armor) {
        this.armor = armor;
    }

    public int getMagicResist() {
        return magicResist;
    }

    public void setMagicResist(int magicResist) {
        this.magicResist = magicResist;
    }

    public float getCritRate() {
        return critRate;
    }

    public void setCritRate(float critRate) {
        this.critRate = critRate;
    }

    public float getCritMultiplier() {
        return critMultiplier;
    }

    public void setCritMultiplier(float critMultiplier) {
        this.critMultiplier = critMultiplier;
    }

    public int getManaRegen() {
        return manaRegen;
    }

    public void setManaRegen(int manaRegen) {
        this.manaRegen = manaRegen;
    }

    public int getStaminaRegen() {
        return staminaRegen;
    }

    public void setStaminaRegen(int staminaRegen) {
        this.staminaRegen = staminaRegen;
    }

    public String getDefaultWeaponId() {
        return defaultWeaponId;
    }

    public void setDefaultWeaponId(String defaultWeaponId) {
        this.defaultWeaponId = defaultWeaponId;
    }

    public String getSkillId() {
        return skillId;
    }

    public void setSkillId(String skillId) {
        this.skillId = skillId;
    }
}
