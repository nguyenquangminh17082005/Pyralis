package io.github.pyralis.controller;

import io.github.pyralis.combat.DamageType;
import java.util.Objects;

/**
 * Cấu hình chu kỳ bẫy 3x3 (Phase 5 - C5.1).
 * - C2: chờ cơ sở 1.10s (ngẫu nhiên), báo trước 0.55s, nổ 0.40s, nghỉ 3.00s.
 * - C3: chờ cơ sở 0.90s (ngẫu nhiên), báo trước 0.50s, nổ 0.40s, nghỉ 2.50s.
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

    /** Cấu hình C2: chờ cơ sở 1.10s, báo trước 0.55s, nổ 0.40s, nghỉ 3.00s, 14 damage phép. */
    public static HazardCycleConfig chapter2Default() {
        return new HazardCycleConfig(1.10f, 0.55f, 0.40f, 3.00f, 14, DamageType.MAGICAL);
    }

    /** Cấu hình C3: chờ cơ sở 0.90s, báo trước 0.50s, nổ 0.40s, nghỉ 2.50s, 16 damage phép. */
    public static HazardCycleConfig chapter3Default() {
        return new HazardCycleConfig(0.90f, 0.50f, 0.40f, 2.50f, 16, DamageType.MAGICAL);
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