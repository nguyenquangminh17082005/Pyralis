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

    /** Room clear can only add gold; kill rewards are a separate once-per-death transaction. */
    public record ClearReward(int gold) {
        public ClearReward { if (gold < 0) throw new IllegalArgumentException("Negative clear reward"); }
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
            if (enemies.size() < 6 || enemies.size() > 9) {
                throw new IllegalArgumentException(
                        "Normal room '" + id + "' must have 6 to 9 enemies, found: " + enemies.size());
            }
        } else if (type == RoomType.BOSS) {
            if (enemies.size() != 1 || !enemies.get(0).isBoss()) {
                throw new IllegalArgumentException(
                        "Boss room '" + id + "' must have exactly 1 BOSS enemy.");
            }
        }
    }
}