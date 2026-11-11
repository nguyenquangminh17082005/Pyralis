package model ;
import combat.ActionResult;
import combat.CombatContext;
import combat.DamageResult;
public abstract class CombatEntity extends Entity {
    protected  Stats baseStats ;
    protected Vitals vitals ;
    protected Equipment equipment ;
    protected  Team team ;
   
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
        // 1. Nếu thực thể đã chết từ trước, bỏ qua không nhận thêm sát thương
        if (vitals.isDead()) {
            return; 
        }

        // 2. Trừ máu dựa vào lượng sát thương cuối cùng (finalDamage)
        // Nhớ thêm dấu trừ (-) để hàm modifyHp hiểu là đang trừ máu
        vitals.modifyHp(-result.getFinalDamage(), baseStats.getMaxHp());

        // 3. Kiểm tra xem sau khi trừ máu thì thực thể có chết không
        if (vitals.isDead()) {
            // Chuyển trạng thái từ sống -> chết thành công.
            // (Sau này hệ thống RoomSession sẽ nhận tín hiệu này để đếm số quái bị hạ)
        }
    }
    public abstract ActionResult tryBasicAttack(CombatContext context, Entity target);
}