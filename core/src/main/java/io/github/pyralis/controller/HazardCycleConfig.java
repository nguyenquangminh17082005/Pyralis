package io.github.pyralis.controller;

import io.github.pyralis.combat.DamageType;
import java.util.Objects;

/**
 * Cấu hình chu kỳ bẫy 3x3 (Phase 5 - C5.1).
 * - C2 (c2_r2): chờ cơ sở 1.20s, báo trước 0.80s, nổ 0.40s, nghỉ 2.60s, 14 ST vật lý.
 * - C3 (c3_r2): chờ cơ sở 1.00s, báo trước 0.70s, nổ 0.40s, nghỉ 2.20s, 16 ST vật lý.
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

    /** Cấu hình C2: báo trước 0.80s đủ cho Đấu sĩ đi bộ lách mép, 14 damage vật lý. */
    public static HazardCycleConfig chapter2Default() {
        return new HazardCycleConfig(1.20f, 0.80f, 0.40f, 2.60f, 14, DamageType.PHYSICAL);
    }

    /** Cấu hình C3: nhịp nhanh hơn một bậc, báo trước 0.70s, 16 damage vật lý. */
    public static HazardCycleConfig chapter3Default() {
        return new HazardCycleConfig(1.00f, 0.70f, 0.40f, 2.20f, 16, DamageType.PHYSICAL);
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