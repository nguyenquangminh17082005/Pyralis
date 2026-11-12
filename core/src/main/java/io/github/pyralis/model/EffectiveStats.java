package io.github.pyralis.model;

public class EffectiveStats {
    // class trang thai sau khi da co them trang bi
    // update suc tan cong , toc do danh , giap , khang phep
    private Stats baseStats ;
    private Equipment equipment ;

    public EffectiveStats(Stats baseStats , Equipment equipment){
        this.baseStats = baseStats;
        this.equipment=equipment;
    }

    public int getTotalAttackPower(){
        return this.baseStats.getBaseAttack() + this.equipment.getWeaponAttackBonus();
    }

    public float getTotalAttackSpeed(){
        return Math.max(.01f, Math.min(5f, this.baseStats.getAttackSpeed() + this.equipment.getWeaponAttackSpeedBonus()));
    }

    public int getTotalArmor(){
        return this.baseStats.getDefenseDamage() + this.equipment.getArmorBonus();
    }

    public int getTotalMagicResist(){
        return this.baseStats.getDefenseMagic() + this.equipment.getMagicResistBonus();
    }
    // cac thuoc tinh trong stats.java tuy khong bi anh huong boi trang bi nhung cu dua vao
    public float getTotalRunSpeed() {
        return this.baseStats.getRunSpeed();
    }

    public float getTotalAttackRange() {
        return this.baseStats.getAttackRange();
    }

    public float getTotalCritRate() {
        return this.baseStats.getCritRate();
    }

    public float getTotalCritMultiplier() {
        return this.baseStats.getCritMultiplier();
    }

    public int getTotalRecoveryMana() {
        return this.baseStats.getRecoveryMana();
    }

    public int getTotalRecoveryStamina() {
        return this.baseStats.getRecoverySta();
    }

}
