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
    public static final int MIN_NORMAL_ENEMIES = 6;
    public static final int MAX_NORMAL_ENEMIES = 9;

    public record EnemySpawnEntry(String definitionId, String spawnId, boolean isBoss) {}

    public record ClearReward(int gold) {
        public ClearReward {
            if (gold < 0) {
                throw new IllegalArgumentException("Negative clear reward");
            }
        }
    }

    public RoomDefinition {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(chapterId, "chapterId cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(enemies, "enemies cannot be null");
        enemies = List.copyOf(enemies);
    }

    /**
     * D4.3: Chap nhan ca phong thuong 6-7 quai (ban cu) va 7-9 quai (Phase 4: C1=7/7/8, C2=7/8/8, C3=8/8/9).
     * Phong BOSS giu dung 1 boss.
     */
    public void validate() {
        if (type == RoomType.NORMAL) {
            if (enemies.size() < MIN_NORMAL_ENEMIES || enemies.size() > MAX_NORMAL_ENEMIES) {
                throw new IllegalArgumentException(
                    "Normal room '" + id + "' must have 6..9 enemies, found: " + enemies.size());
            }
        } else if (type == RoomType.BOSS) {
            if (enemies.size() != 1 || !enemies.get(0).isBoss()) {
                throw new IllegalArgumentException(
                    "Boss room '" + id + "' must have exactly 1 BOSS enemy.");
            }
        }
    }
}
