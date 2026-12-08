package io.github.pyralis.combat;

import io.github.pyralis.controller.HazardCycleController;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Team;
import io.github.pyralis.world.HazardZone;
import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * B5.1: Xử lý sát thương vùng bẫy 4x4 đi qua CombatSystem chung.
 * - Dùng nguồn môi trường ENVIRONMENTAL_SOURCE_ID (-500L), không giả làm quái/boss.
 * - Mỗi lượt ACTIVE (attackId) chỉ queue tối đa 1 hit cho mỗi mục tiêu hợp lệ.
 * - I-frame (dash / hurt protection) và giảm trừ giáp/kháng phép do CombatSystem quyết định.
 */
final class HazardZoneDamage {
    private record CycleHit(long attackId, long targetId) {}

    private final CombatSystem combatSystem;
    private final Set<CycleHit> queuedHits = new HashSet<>();

    HazardZoneDamage(CombatSystem combatSystem) {
        this.combatSystem = Objects.requireNonNull(combatSystem, "combatSystem");
    }

    void applyActiveHazards(Collection<HazardStateView> states, float timestamp,
                            Collection<? extends CombatEntity> targets) {
        if (states == null || states.isEmpty() || targets == null || targets.isEmpty()) {
            return;
        }
        for (HazardStateView state : states) {
            if (state == null || !state.isActive() || state.attackId() == 0L || state.rawDamage() <= 0) {
                continue;
            }
            HazardZone zone = state.zone();
            for (CombatEntity target : targets) {
                if (target == null || target.getTeam() != Team.PLAYER || target.getVitals().isDead()) {
                    continue;
                }
                if (!overlaps(zone, target)) {
                    continue;
                }
                if (!queuedHits.add(new CycleHit(state.attackId(), target.getId()))) {
                    continue;
                }
                combatSystem.queueDamage(DamageEvent.fixed(
                        HazardCycleController.ENVIRONMENTAL_SOURCE_ID,
                        target.getId(),
                        state.attackId(),
                        state.rawDamage(),
                        0f,
                        1f,
                        state.damageType(),
                        timestamp
                ));
            }
        }
    }

    private static boolean overlaps(HazardZone zone, CombatEntity target) {
        float halfW = target.getHitbox().getWidth() * 0.5f;
        float halfH = target.getHitbox().getHeight() * 0.5f;
        float targetLeft = target.getPosition().getX() - halfW;
        float targetRight = target.getPosition().getX() + halfW;
        float targetBottom = target.getPosition().getY() - halfH;
        float targetTop = target.getPosition().getY() + halfH;

        float zoneLeft = zone.x();
        float zoneRight = zone.x() + zone.width();
        float zoneBottom = zone.y();
        float zoneTop = zone.y() + zone.height();

        return targetRight > zoneLeft
                && targetLeft < zoneRight
                && targetTop > zoneBottom
                && targetBottom < zoneTop;
    }

    void clear() {
        queuedHits.clear();
    }
}