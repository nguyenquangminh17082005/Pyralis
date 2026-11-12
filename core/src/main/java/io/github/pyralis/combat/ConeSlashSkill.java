package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;

public class ConeSlashSkill implements Skill {

    // cac hang so cau hinh chieu thuc theo dac ta (muc 7.1)
    private static final int MANA_COST = 12;
    private static final float COOLDOWN = 5.0f; // tinh bang giay
    private static final float RADIUS = 2.2f; // ban kinh 2.2 tile
    private static final float CONE_ANGLE = 90.0f; // quat 90 do
    private static final float DAMAGE_COEFFICIENT = 1.8f; // x1.8 sat thuong vat ly

    private CombatEntity caster; // nguoi tung chieu (chu so huu)
    private float nextAvailableTime; // thoi diem hoi chieu xong

    // constructor nhan vao nguoi tung chieu
    public ConeSlashSkill(CombatEntity caster) {
        this.caster = caster;
        this.nextAvailableTime = 0f;
    }

    public float damageCoefficient() { return DAMAGE_COEFFICIENT * caster.getSkillDamageMultiplier(); }

    @Override
    public Object getPreview(CombatContext context, Position aimDirection) {
        // tra ve du lieu hinh hoc cho UI ve tia ngam truoc khi danh
        // tam thoi tra ve mang float chua thong so ban kinh va goc quet de UI tu ve
        return new float[]{RADIUS, CONE_ANGLE};
    }

    @Override
    public ActionResult tryCast(CombatContext context, Position aimDirection) {
        // 1. kiem tra thoi gian hoi chieu (cooldown)
        if (context.getSimulationTime() < nextAvailableTime) {
            return ActionResult.ON_COOLDOWN;
        }

        // 2. kiem tra nang luong (mana)
        if (caster.getVitals().getMana() < MANA_COST) {
            return ActionResult.NOT_ENOUGH_MANA;
        }

        // 3. tru mana va dat lai thoi gian hoi chieu
        // goi getStats() hoac ham tuong duong trong CombatEntity de lay MaxMana
        int maxMana = caster.getBaseStats().getMaxMana();
        caster.getVitals().modifyMana(-MANA_COST, maxMana);

        // thiet lap thoi gian hoi chieu cho lan tiep theo
        nextAvailableTime = context.getSimulationTime() + COOLDOWN;

        // 4. xu ly quet sat thuong dien rong (hinh quat)
        // doan code duoi day la pseudo-code de tich hop voi CombatSystem sau nay
        /*
        for (CombatEntity enemy : context.getEnemiesInRoom()) {
            // b1: kiem tra khoang cach tu caster den enemy <= RADIUS
            // b2: kiem tra goc giua aimDirection va vector (enemy - caster) <= CONE_ANGLE / 2
            // b3: dung raycast kiem tra khong bi tuong che

            if (isValidTarget) {
                // tinh sat thuong va tao DamageEvent de dua vao hang doi
                int damage = DamageCalculator.calculateFinalDamage(caster, enemy, DAMAGE_COEFFICIENT, DamageType.PHYSICAL);
                DamageEvent event = new DamageEvent(caster.getId(), enemy.getId(), DAMAGE_COEFFICIENT, DamageType.PHYSICAL, context.getSimulationTime());

                // hoac tru mau truc tiep tuy vao thiet ke cua CombatSystem
                enemy.receiveDamage(new DamageResult(damage));
            }
        }
        */

        // tra ve thanh cong vi chieu thuc da duoc thi trien
        return ActionResult.SUCCESS;
    }
}
