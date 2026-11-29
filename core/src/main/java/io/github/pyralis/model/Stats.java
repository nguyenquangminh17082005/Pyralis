package io.github.pyralis.model;

public class Stats {

    private int MaxHp; // chi so hp toi da
    private int MaxMana; // chi so mana toi da
    private int MaxSta; // chi so stamina toi da
    private int BaseAttack; // chi so tan cong co ban
    private boolean FlagTypeAttack; // kieu danh thuong true la vat ly , con false la phep
    private float RunSpeed; // toc do chay don vi tile/giay
    private float AttackSpeed; // toc do danh lan/giay
    private float AttackRange; // tam danh cua nhan vat
    private int DefenseDamage; // chi so giam sat thuong vat ly
    private int DefenseMagic; // chi so giam sat thuong phep
    private float CritRate; // ti le chi mang
    private float CritMultiplier; // he so khi chi mang lay la 1,5 sat thuong ma minh gay ra
    private float RecoveryMana; // so mana hoi moi giay (ho tro hoi le 1.5)
    private int RecoverySta; // so stamina hoi moi giay

    public void setMaxHp(int maxHp) {
        this.MaxHp = Math.max(0, maxHp);
    }

    public void setMaxMana(int maxMana) {
        this.MaxMana = Math.max(0, maxMana);
    }

    public void setMaxSta(int maxSta) {
        this.MaxSta = Math.max(0, maxSta);
    }

    public void setBaseAttack(int baseAttack) {
        this.BaseAttack = Math.max(0, baseAttack);
    }

    public void setFlagTypeAttack(boolean flagTypeAttack) {
        this.FlagTypeAttack = flagTypeAttack;
    }

    public void setRunSpeed(float runSpeed) {
        this.RunSpeed = Math.max(0.01f, runSpeed);
    }

    public void setAttackSpeed(float attackSpeed) {
        this.AttackSpeed = Math.max(0.01f, Math.min(5f, attackSpeed));
    }

    public void setAttackRange(float attackRange) {
        this.AttackRange = Math.max(0.1f, attackRange);
    }

    public void setDefenseDamage(int defenseDamage) {
        this.DefenseDamage = Math.max(0, defenseDamage);
    }

    public void setDefenseMagic(int defenseMagic) {
        this.DefenseMagic = Math.max(0, defenseMagic);
    }

    public void setCritRate(float critRate) {
        this.CritRate = Math.max(0f, Math.min(1f, critRate));
    }

    public void setCritMultiplier(float critMultiplier) {
        this.CritMultiplier = Math.max(1f, critMultiplier);
    }

    public void setRecoveryMana(float recoveryMana) {
        this.RecoveryMana = Math.max(0f, recoveryMana);
    }

    public void setRecoverySta(int recoverySta) {
        this.RecoverySta = Math.max(0, recoverySta);
    }

    public Stats(int maxHp, int maxMana, int maxSta, int baseAttack,
            boolean flagTypeAttack, float runSpeed, float attackSpeed, float attackRange,
            int defenseDamage, int defenseMagic, float critRate, float critMultiplier,
            float recoveryMana, int recoverySta) {
        setMaxHp(maxHp);
        setMaxMana(maxMana);
        setMaxSta(maxSta);
        setBaseAttack(baseAttack);
        setFlagTypeAttack(flagTypeAttack);
        setRunSpeed(runSpeed);
        setAttackSpeed(attackSpeed);
        setAttackRange(attackRange);
        setDefenseDamage(defenseDamage);
        setDefenseMagic(defenseMagic);
        setCritRate(critRate);
        setCritMultiplier(critMultiplier);
        setRecoveryMana(recoveryMana);
        setRecoverySta(recoverySta);
    }

    public int getMaxHp() {
        return MaxHp;
    }

    public int getMaxMana() {
        return MaxMana;
    }

    public int getMaxSta() {
        return MaxSta;
    }

    public int getBaseAttack() {
        return BaseAttack;
    }

    public boolean isFlagTypeAttack() {
        return FlagTypeAttack;
    }

    public float getRunSpeed() {
        return RunSpeed;
    }

    public float getAttackSpeed() {
        return AttackSpeed;
    }

    public float getAttackRange() {
        return AttackRange;
    }

    public int getDefenseDamage() {
        return DefenseDamage;
    }

    public int getDefenseMagic() {
        return DefenseMagic;
    }

    public float getCritRate() {
        return CritRate;
    }

    public float getCritMultiplier() {
        return CritMultiplier;
    }

    public float getRecoveryMana() {
        return RecoveryMana;
    }

    public int getRecoverySta() {
        return RecoverySta;
    }
}