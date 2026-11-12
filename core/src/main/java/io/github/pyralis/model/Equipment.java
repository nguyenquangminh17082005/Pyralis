package io.github.pyralis.model;

public class Equipment {

    private int weaponAttackBonus;
    private float weaponAttackSpeedBonus;

    private int armorBonus;
    private int magicResistBonus;

    // khoi tao o trang thai mac dinh khi chua co gi
    public Equipment() {
        this.weaponAttackBonus = 0;
        this.weaponAttackSpeedBonus = 0f;
        this.armorBonus = 0;
        this.magicResistBonus = 0;
    }


    public int getWeaponAttackBonus() {
        return weaponAttackBonus;
    }

    public float getWeaponAttackSpeedBonus() {
        return weaponAttackSpeedBonus;
    }

    public int getArmorBonus() {
        return armorBonus;
    }

    public int getMagicResistBonus() {
        return magicResistBonus;
    }

    // doi vu khi , se co tan cong them va toc danh
    public void equipWeapon(int attackBonus, float attackSpeedBonus) {
        this.weaponAttackBonus = attackBonus;
        this.weaponAttackSpeedBonus = attackSpeedBonus;
    }

    // doi ao giap se co giap moi va khang phep moi
    public void equipArmor(int armor, int magicResist) {
        this.armorBonus = armor;
        this.magicResistBonus = magicResist;
    }
}
