package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;

public interface EnemyAttackSink {
    /** Offset in seconds from the current controller tick, used for ordered hits and i-frames. */
    default void onAttackTime(float offsetSeconds) {}

    /**
     * Đòn đánh cận chiến đơn mục tiêu (Lính Tro).
     */
    void onMeleeStrike(EnemyCombatEntity attacker, int rawDamage, DamageType damageType, float range);

    /**
     * Đòn chém hình quạt (Vệ Binh Cổng Tro: góc 90 độ, tầm 2.2 tile, 16 ST vật lý).
     */
    void onConeAttack(EnemyCombatEntity attacker, Vector2 direction, float coneAngleDeg, float range, int rawDamage, DamageType damageType);

    /**
     * Phóng 1 viên đạn từ quái thường hoặc Boss (tốc độ, tầm bay, bán kính, loại sát thương).
     */
    void onSpawnProjectile(
            EnemyCombatEntity attacker,
            Vector2 origin,
            Vector2 direction,
            float speed,
            float maxRange,
            float radius,
            int rawDamage,
            DamageType damageType
    );

    /**
     * Sát thương khi Boss lao chạm người chơi (tối đa 1 lần mỗi lượt lao - Mục 4.3).
     */
    void onDashImpact(EnemyCombatEntity boss, int rawDamage, DamageType damageType);
}
