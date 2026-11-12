package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.combat.DamageResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class CombatSystem {

    // hang doi chua cac su kien sat thuong xay ra trong 1 frame
    private List<DamageEvent> damageQueue;

    public CombatSystem() {
        this.damageQueue = new ArrayList<>();
    }

    // cac chieu thuc hoac vien dan khi trung dich se goi ham nay de xep hang sat thuong
    public void queueDamage(DamageEvent event) {
        if (event != null) {
            damageQueue.add(event);
        }
    }

    // ham nay duoc goi moi tick (frame) trong game loop de xu ly toan bo sat thuong
    // map activeEntities do he thong RoomSession cung cap (chua toan bo nguoi choi va quai)
    public void processCombatTick(CombatContext context, Map<Long, CombatEntity> activeEntities) {
        if (damageQueue.isEmpty()) {
            return;
        }

        // 1. sap xep cac su kien theo thoi gian (timestamp) de uu tien don nao cham truoc
        damageQueue.sort(Comparator.comparingDouble(DamageEvent::getTimestamp));

        // 2. duyet qua tung su kien va ap dung sat thuong
        for (DamageEvent event : damageQueue) {
            CombatEntity attacker = activeEntities.get(event.getAttackerId());
            CombatEntity target = activeEntities.get(event.getTargetId());

            // kiem tra tinh hop le: ca hai phai ton tai va nan nhan chua chet
            if (attacker != null && target != null && !target.getVitals().isDead()) {

                // khong co friendly fire (dong doi khong danh nhau)
                if (attacker.getTeam() != target.getTeam()) {

                    // goi DamageCalculator tinh toan sat thuong cuoi cung (tru giap/khang phep, chi mang)
                    int finalDamage = DamageCalculator.calculateFinalDamage(
                        attacker,
                        target,
                        event.getDamageCoefficient(),
                        event.getDamageType()
                    );

                    // ap dung sat thuong vao nan nhan
                    target.receiveDamage(new DamageResult(finalDamage));
                }
            }
        }

        // 3. xu ly xong thi xoa sach hang doi de chuan bi cho frame tiep theo
        damageQueue.clear();
    }

    // ham ho tro de UI hoac Controller goi khi nguoi choi bam chuot danh thuong
    public ActionResult executeBasicAttack(CombatEntity attacker, CombatEntity target, CombatContext context) {
        if (attacker == null) {
            return ActionResult.OUT_OF_RANGE;
        }
        return attacker.tryBasicAttack(context, target);
    }
}
