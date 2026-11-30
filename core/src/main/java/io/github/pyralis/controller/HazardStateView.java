package io.github.pyralis.controller;

import io.github.pyralis.combat.DamageType;
import io.github.pyralis.world.HazardZone;
import java.util.Objects;

/**
 * Snapshot bất biến bàn giao cho E (E5.1 vẽ cảnh báo/VFX/SFX) và B (B5.1 áp sát thương 1 hit/lượt ACTIVE).
 * Animation và renderer tuyệt đối không tự tạo damage từ view này.
 */
public record HazardStateView(
        String hazardId,
        HazardZone zone,
        Phase phase,
        int cycleNumber,
        long attackId,
        float remainingSeconds,
        float phaseDurationSeconds,
        float progress,
        float facingDegrees,
        int rawDamage,
        DamageType damageType
) {
    public enum Phase { WAITING, WARNING, ACTIVE, RECOVERING, CLOSED }

    public HazardStateView {
        Objects.requireNonNull(hazardId, "hazardId");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(damageType, "damageType");
    }

    public boolean isWarning() {
        return phase == Phase.WARNING;
    }

    public boolean isActive() {
        return phase == Phase.ACTIVE;
    }

    public boolean isClosed() {
        return phase == Phase.CLOSED;
    }

    /** Khóa chống trùng cue âm thanh/hiệu ứng theo từng lượt kích hoạt. */
    public String activationKey() {
        return hazardId + ":cycle:" + cycleNumber;
    }
}