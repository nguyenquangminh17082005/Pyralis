package io.github.pyralis.model;

public class Vitals {
    private int hp; // mau hien tai
    private int mana; // mana hien tai
    private int stamina; // stamina hien tai

    public int getHp() {
        return hp;
    }

    public int getMana() {
        return mana;
    }

    public int getStamina() {
        return stamina;
    }

    public void modifyHp(int amount, int maxHp) {
        this.hp = Math.max(0, Math.min(maxHp, this.hp + amount));
    }

    public void modifyMana(int amount, int maxMana) {
        this.mana = Math.max(0, Math.min(maxMana, this.mana + amount));
    }

    public void modifyStamina(int amount, int maxStamina) {
        this.stamina = Math.max(0, Math.min(maxStamina, this.stamina + amount));
    }


    public void setInitialHp(int initialHp, int maxHp) {
        this.hp = Math.max(0, Math.min(initialHp, maxHp));
    }

    public void setInitialMana(int initialMana, int maxMana) {
        this.mana = Math.max(0, Math.min(initialMana, maxMana));
    }

    public void setInitialStamina(int initialStamina, int maxStamina) {
        this.stamina = Math.max(0, Math.min(initialStamina, maxStamina));
    }

    public Vitals(int initialHp, int maxHp, int initialMana, int maxMana, int initialStamina, int maxStamina) {
        setInitialHp(initialHp, maxHp);
        setInitialMana(initialMana, maxMana);
        setInitialStamina(initialStamina, maxStamina);
    }


    public boolean isDead() {
        return this.hp <= 0;
    }
}
