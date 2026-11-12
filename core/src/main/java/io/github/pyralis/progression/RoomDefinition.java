package io.github.pyralis.progression;

import java.util.List;
import java.util.Objects;

public record RoomDefinition(
    String id,
    String chapterId,
    RoomType type,
    String mapPath,
    String playerSpawn,
    String portalSpawn,
    List<EnemySpawnEntry> enemies,
    ClearReward clearReward,
    String nextRoomId,
    String nextChapterId,
    String bossStoryId,
    boolean isFinalBossRoom
) {
    public record EnemySpawnEntry(String definitionId, String spawnId, boolean isBoss) {}

    public record ClearReward(
        int gold,
        int hpPotions,
        int manaPotions,
        String rewardWeaponId,
        int weaponAttackBonus,
        String rewardArmorId,
        int armorPhysicalBonus,
        int armorMagicBonus
    ) {
        public static ClearReward normalRoom(int gold, int hpPotions, int manaPotions) {
            return new ClearReward(gold, hpPotions, manaPotions, null, 0, null, 0, 0);
        }
    }

    public RoomDefinition {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(chapterId, "chapterId cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(enemies, "enemies cannot be null");
        enemies = List.copyOf(enemies);
    }

    public void validate() {
        if (type == RoomType.NORMAL) {
            if (enemies.size() < 6 || enemies.size() > 7) {
                throw new IllegalArgumentException(
                    "Normal room '" + id + "' must have 6 or 7 enemies, found: " + enemies.size());
            }
        } else if (type == RoomType.BOSS) {
            if (enemies.size() != 1 || !enemies.get(0).isBoss()) {
                throw new IllegalArgumentException(
                    "Boss room '" + id + "' must have exactly 1 BOSS enemy.");
            }
        }
    }
}
