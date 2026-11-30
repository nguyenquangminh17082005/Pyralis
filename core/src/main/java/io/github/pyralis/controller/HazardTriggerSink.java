package io.github.pyralis.controller;

import io.github.pyralis.combat.DamageType;
import io.github.pyralis.world.HazardZone;

/**
 * Hợp đồng sự kiện chuyển pha của bẫy môi trường (C5.1 -> B5.1 / E5.1).
 * Mỗi hàm chỉ được gọi đúng một lần khi bẫy chuyển pha theo simulation clock, không bao giờ gọi mỗi frame.
 */
public interface HazardTriggerSink {
    HazardTriggerSink NOOP = new HazardTriggerSink() {};

    /** Gọi đúng 1 lần khi bẫy vào pha báo trước (E5.1 phát cue âm thanh cảnh báo 1 lần/lượt). */
    default void onWarningStarted(HazardZone zone, int cycleNumber, float warningDuration, float eventTime) {}

    /** Gọi đúng 1 lần khi bẫy bắt đầu pha tác động (B5.1 mở cửa sổ tối đa 1 hit/mục tiêu cho attackId này). */
    default void onActiveStarted(HazardZone zone, int cycleNumber, long attackId,
                                 float activeDuration, int rawDamage, DamageType damageType, float eventTime) {}

    /** Gọi đúng 1 lần khi bẫy kết thúc pha tác động và chuyển sang pha nghỉ. */
    default void onActiveEnded(HazardZone zone, int cycleNumber, long attackId, float eventTime) {}
}