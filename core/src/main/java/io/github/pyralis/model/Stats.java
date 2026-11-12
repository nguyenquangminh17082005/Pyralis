
package io.github.pyralis.model;

public class Stats{

    private int MaxHp ; // chi so hp toi da
    private int MaxMana ; // chi so mana toi da
    private int MaxSta ; // chi so stamina toi da
    private int BaseAttack ; // chi so tan cong co ban
    private boolean FlagTypeAttack ; // kieu danh thuong true la vat ly , con false la phep
    private float RunSpeed ; // toc do chay don vi tile/giay
    private float AttackSpeed ; // toc do danh lan/giay
    private float AttackRange ; // tam danh cua nhan vat
    private int DefenseDamage ; // chi so giam sat thuong vat ly
    private int DefenseMagic ; // chi so giam sat thuong phep
    private float CritRate ; // ti le chi mang
    private float CritMultiplier ; // he so khi chi mang lay la 1,5 sat thuong ma minh gay ra
    private int RecoveryMana ;  // so mana hoi moi giay
    private int RecoverySta ;  // so stamina hoi moi giay

    public void setMaxHp(int maxHp) {
        this.MaxHp = Math.max(0, maxHp); // mau toi da khong duoc am
    }

    public void setMaxMana(int maxMana) {
        this.MaxMana = Math.max(0, maxMana); // mana toi da khong duoc am
    }

    public void setMaxSta(int maxSta) {
        this.MaxSta = Math.max(0, maxSta); // stamina toi da khong duoc am
    }

    public void setBaseAttack(int baseAttack) {
        this.BaseAttack = Math.max(0, baseAttack); // sat thuong co ban khong duoc am
    }

    public void setFlagTypeAttack(boolean flagTypeAttack) {
        this.FlagTypeAttack = flagTypeAttack; // kieu boolean khong can chan
    }

    public void setRunSpeed(float runSpeed) {
        this.RunSpeed = Math.max(0.01f, runSpeed); // toc do chay phai lon hon 0
    }

    public void setAttackSpeed(float attackSpeed) {
        this.AttackSpeed = Math.max(0.01f, Math.min(5f, attackSpeed)); // toc danh lon hon 0 va toi da 5 lan tren giay
    }

    public void setAttackRange(float attackRange) {
        this.AttackRange = Math.max(0.1f, attackRange); // tam danh phai lon hon 0
    }

    public void setDefenseDamage(int defenseDamage) {
        this.DefenseDamage = Math.max(0, defenseDamage); // giap vat ly lon hon hoac bang 0
    }

    public void setDefenseMagic(int defenseMagic) {
        this.DefenseMagic = Math.max(0, defenseMagic); // khang phep lon hon hoac bang 0
    }

    public void setCritRate(float critRate) {
        this.CritRate = Math.max(0f, Math.min(1f, critRate)); // ti le chi mang nam trong khoang 0 den 1
    }

    public void setCritMultiplier(float critMultiplier) {
        this.CritMultiplier = Math.max(1f, critMultiplier); // he so chi mang tu 1 tro len
    }

    public void setRecoveryMana(int recoveryMana) {
        this.RecoveryMana = Math.max(0, recoveryMana); // toc do hoi mana khong duoc am
    }

    public void setRecoverySta(int recoverySta) {
        this.RecoverySta = Math.max(0, recoverySta); // toc do hoi stamina khong duoc am
    }

    public Stats(int maxHp, int maxMana, int maxSta, int baseAttack,
            boolean flagTypeAttack, float runSpeed, float attackSpeed, float attackRange,
            int defenseDamage, int defenseMagic, float critRate, float critMultiplier,
            int recoveryMana, int recoverySta){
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

    public int getRecoveryMana() {
        return RecoveryMana;
    }

    public int getRecoverySta() {
        return RecoverySta;
    }

}
