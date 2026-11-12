package io.github.pyralis.combat;

import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.EffectiveStats;

public class DamageCalculator {

    // Lớp utility không cần khởi tạo
    private DamageCalculator() {}

    /**
     * Tính toán tổng sát thương đầu ra dựa theo công thức đặc tả.
     * @param attacker Người tấn công
     * @param target Mục tiêu bị tấn công
     * @param skillCoefficient Hệ số của đòn đánh/chiêu thức
     * @param damageType Loại sát thương (Vật lý / Phép thuật)
     * @return Sát thương cuối cùng (đảm bảo >= 1)
     */
    public static int calculateFinalDamage(CombatEntity attacker, CombatEntity target, float skillCoefficient, DamageType damageType) {

        // 1. Tính sát thương thô (Raw Damage)
        EffectiveStats attackerStats = attacker.getEffectiveStats();
        int power = attackerStats.getTotalAttackPower();
        float rawDamage = power * skillCoefficient;

        // 2. Tính tỷ lệ và hệ số Chí mạng (Critical)
        float critRate = attackerStats.getTotalCritRate();
        float critMultiplier = attackerStats.getTotalCritMultiplier();

        boolean isCritical = Math.random() < critRate;
        float beforeArmor = rawDamage * (isCritical ? critMultiplier : 1f);

        // 3. Tính toán giảm trừ phòng thủ của mục tiêu
        EffectiveStats targetStats = target.getEffectiveStats();
        int defense = 0;

        if (damageType == DamageType.PHYSICAL) {
            defense = targetStats.getTotalArmor();
        } else if (damageType == DamageType.MAGICAL) {
            defense = targetStats.getTotalMagicResist();
        }

        // 4. Áp dụng công thức sát thương cuối cùng
        float calculatedDamage = beforeArmor * 100f / (100f + defense);

        // Làm tròn thành số nguyên và đảm bảo sát thương tối thiểu luôn là 1
        return Math.max(1, Math.round(calculatedDamage));
    }
}
