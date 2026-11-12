package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;

public class ProjectileSkill implements Skill {

    // cac hang so cau hinh chieu thuc theo dac ta (muc 7.1)
    private static final int MANA_COST = 20;
    private static final float COOLDOWN = 4.0f; // tinh bang giay
    private static final float PROJECTILE_RADIUS = 0.18f; // ban kinh vien dan
    private static final float PROJECTILE_SPEED = 12.0f; // toc do 12 tile/giay
    private static final float MAX_RANGE = 9.0f; // tam bay toi da
    private static final float DAMAGE_COEFFICIENT = 2.0f; // x2.0 sat thuong phep

    private CombatEntity caster; // nguoi tung chieu
    private float nextAvailableTime; // thoi diem hoi chieu xong

    public ProjectileSkill(CombatEntity caster) {
        this.caster = caster;
        this.nextAvailableTime = 0f;
    }

    public float damageCoefficient() { return DAMAGE_COEFFICIENT * caster.getSkillDamageMultiplier(); }

    @Override
    public Object getPreview(CombatContext context, Position aimDirection) {
        // tra ve du lieu hinh hoc cho UI ve tia ngam (duong thang)
        // gom tam bay toi da va ban kinh cua vien dan de UI hien thi
        return new float[]{MAX_RANGE, PROJECTILE_RADIUS};
    }

    @Override
    public ActionResult tryCast(CombatContext context, Position aimDirection) {
        // 1. kiem tra thoi gian hoi chieu
        if (context.getSimulationTime() < nextAvailableTime) {
            return ActionResult.ON_COOLDOWN;
        }

        // 2. kiem tra nang luong
        if (caster.getVitals().getMana() < MANA_COST) {
            return ActionResult.NOT_ENOUGH_MANA;
        }

        // 3. tru mana va dat lai thoi gian hoi chieu
        int maxMana = caster.getBaseStats().getMaxMana();
        caster.getVitals().modifyMana(-MANA_COST, maxMana);
        nextAvailableTime = context.getSimulationTime() + COOLDOWN;

        // 4. sinh ra dan (projectile)
        // tinh toan vector van toc dua tren huong ngam va toc do dan
        Position velocity = new Position(
            aimDirection.getX() * PROJECTILE_SPEED,
            aimDirection.getY() * PROJECTILE_SPEED
        );

        // TODO: lay 1 vien dan tu Object Pool cua he thong thay vi new moi
        // tam thoi dung tu khoa new de code chay duoc truoc khi ghep pool
        Projectile projectile = new Projectile();

        // bom du lieu vao vien dan bang ham init ban da viet truoc do
        projectile.init(
            caster.getId(),
            caster.getTeam(),
            damageCoefficient(),
            DamageType.MAGICAL,
            caster.getPosition(), // xuat phat tu vi tri cua nguoi ban
            velocity,
            MAX_RANGE
        );

        // TODO: them projectile vua tao vao danh sach thuc the cua phong (RoomSession)
        // (Doan nay se mo ra khi ban ghep code voi nguoi lam Room)

        return ActionResult.SUCCESS; // bao cao chieu thuc da tung ra hop le
    }
}
