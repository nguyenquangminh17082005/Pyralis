package io.github.pyralis.combat;

/** Emitted only after an authoritative hit passes team, duplicate and invulnerability checks. */
public record CombatHitEvent(
        String roomInstanceId,
        String hitId,
        long attackerId,
        long targetId,
        int finalDamage,
        boolean crit,
        int currentHp,
        int maxHp,
        float x,
        float y,
        float timestamp
) {
    public CombatHitEvent {
        if (roomInstanceId == null || hitId == null || hitId.isBlank()
                || finalDamage <= 0 || currentHp < 0 || maxHp <= 0
                || !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(timestamp)) {
            throw new IllegalArgumentException("Invalid combat hit event");
        }
    }

    public CombatHitEvent(
            String roomInstanceId,
            String hitId,
            long attackerId,
            long targetId,
            int finalDamage,
            int currentHp,
            int maxHp,
            float x,
            float y,
            float timestamp
    ) {
        this(roomInstanceId, hitId, attackerId, targetId, finalDamage, false, currentHp, maxHp, x, y, timestamp);
    }
}