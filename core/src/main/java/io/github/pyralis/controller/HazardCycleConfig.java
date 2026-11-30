package io.github.pyralis.controller;

import io.github.pyralis.combat.DamageType;
import java.util.Objects;

/**
 * Cấu hình chu kỳ bẫy 4x4 (Phase 5 - C5.1).
 * Mọi thời lượng đều là bội số chính xác của tick 1/60s để ổn định theo simulation clock.
 */
public record HazardCycleConfig(
        float waitingDuration,
        float warningDuration,
        float activeDuration,
        float recoverDuration,
        int rawDamage,
        DamageType damageType
) {
    public HazardCycleConfig {
        requirePositiveFinite(waitingDuration, "waitingDuration");
        requirePositiveFinite(warningDuration, "warningDuration");
        requirePositiveFinite(activeDuration, "activeDuration");
        requirePositiveFinite(recoverDuration, "recoverDuration");
        if (rawDamage <= 0) {
            throw new IllegalArgumentException("rawDamage must be positive");
        }
        Objects.requireNonNull(damageType, "damageType");
    }

    /** Cấu hình mặc định phòng thử C2 (c2_r2): tổng chu kỳ 4.30s, báo trước 0.90s, 14 damage phép. */
    public static HazardCycleConfig chapter2Default() {
        return new HazardCycleConfig(1.80f, 0.90f, 0.45f, 1.15f, 14, DamageType.MAGICAL);
    }

    /** Cấu hình căng tay hơn nếu nhóm mở rộng sang phòng thường C3: tổng chu kỳ 3.80s, báo trước 0.80s, 16 damage phép. */
    public static HazardCycleConfig chapter3Default() {
        return new HazardCycleConfig(1.50f, 0.80f, 0.45f, 1.05f, 16, DamageType.MAGICAL);
    }

    public static HazardCycleConfig forChapter(int chapterNumber) {
        return chapterNumber >= 3 ? chapter3Default() : chapter2Default();
    }

    public float totalCycleDuration() {
        return waitingDuration + warningDuration + activeDuration + recoverDuration;
    }

    private static void requirePositiveFinite(float value, String name) {
        if (!Float.isFinite(value) || value <= 0f) {
            throw new IllegalArgumentException(name + " must be finite and positive");
        }
    }
}