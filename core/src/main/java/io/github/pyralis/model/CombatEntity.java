package io.github.pyralis.model;
import io.github.pyralis.combat.ActionResult;
import io.github.pyralis.combat.CombatContext;
import io.github.pyralis.combat.DamageResult;
import java.util.Objects;
import java.util.function.Consumer;

public abstract class CombatEntity extends Entity {
    protected  Stats baseStats ;
    protected Vitals vitals ;
    protected Equipment equipment ;
    protected  Team team ;
    private Consumer<CombatEntity> deathListener;
    private boolean deathEventFired;
    private float skillDamageMultiplier = 1f;
    public float getSkillDamageMultiplier() { return skillDamageMultiplier; }
    public void setSkillDamageMultiplier(float value) {
        if (!Float.isFinite(value) || value < 1f) throw new IllegalArgumentException("Invalid skill multiplier");
        skillDamageMultiplier = value;
    }

    public Stats getBaseStats() {
        return baseStats;
    }

    public Vitals getVitals() {
        return vitals;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public Team getTeam() {
        return team;
    }

    public EffectiveStats getEffectiveStats() {

        return new EffectiveStats(this.baseStats, this.equipment);
    }

    public CombatEntity(long id , Position position , Bounds hitbox , Stats baseStats ,
        Vitals vitals , Equipment equipment , Team team
    ){
        super(id , position ,hitbox);
        this.baseStats = baseStats;
        this.vitals = vitals;
        this.equipment = equipment;
        this.team = team;
    }

    public void receiveDamage(DamageResult result) {
        Objects.requireNonNull(result, "result");
        // 1. Nếu thực thể đã chết từ trước, bỏ qua không nhận thêm sát thương
        if (vitals.isDead() || result.getFinalDamage() <= 0) {
            return;
        }

        // 2. Trừ máu dựa vào lượng sát thương cuối cùng (finalDamage)
        // Nhớ thêm dấu trừ (-) để hàm modifyHp hiểu là đang trừ máu
        vitals.modifyHp(-result.getFinalDamage(), baseStats.getMaxHp());

        // 3. Kiểm tra xem sau khi trừ máu thì thực thể có chết không
        if (vitals.isDead() && !deathEventFired) {
            deathEventFired = true;
            if (deathListener != null) {
                deathListener.accept(this);
            }
        }
    }

    /** Registers the room-owned callback used to report a combat death exactly once. */
    public void setDeathListener(Consumer<CombatEntity> deathListener) {
        this.deathListener = deathListener;
    }

    public abstract ActionResult tryBasicAttack(CombatContext context, Entity target);
}
