package io.github.pyralis.progression;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class RoomSession {
    public static final float ENTRY_COUNTDOWN_SECONDS = 0.8f;
    public static final int GOLD_PER_NORMAL_ENEMY = 8;

    private final String roomInstanceId;
    private final RoomDefinition definition;
    private final Set<Long> spawnedEnemyIds = new HashSet<>();
    private final Set<Long> defeatedEnemyIds = new HashSet<>();

    private RoomState state = RoomState.LOADING;
    private float entryCountdown = ENTRY_COUNTDOWN_SECONDS;
    private boolean spawnCompleted = false;
    private int expectedEnemyCount = 0;
    private int pendingEnemyKillGold = 0;
    private boolean rewardsGranted = false;
    private boolean portalPrepared = false;

    public RoomSession(RoomDefinition definition) {
        this.definition = Objects.requireNonNull(definition, "definition cannot be null");
        this.definition.validate();
        this.roomInstanceId = UUID.randomUUID().toString();
    }

    public void completeSpawn(Collection<Long> runtimeEnemyEntityIds) {
        if (state != RoomState.LOADING) {
            throw new IllegalStateException("Can only complete spawn in LOADING state.");
        }
        if (runtimeEnemyEntityIds == null || runtimeEnemyEntityIds.size() != definition.enemies().size()) {
            throw new IllegalArgumentException(
                "Spawned enemy count mismatch! Expected: " + definition.enemies().size());
        }
        spawnedEnemyIds.clear();
        spawnedEnemyIds.addAll(runtimeEnemyEntityIds);
        if (spawnedEnemyIds.size() != definition.enemies().size()) {
            throw new IllegalArgumentException("Duplicate runtime enemy IDs detected during spawn.");
        }
        this.expectedEnemyCount = spawnedEnemyIds.size();
        this.spawnCompleted = true;
    }

    public void updateLoadingCountdown(float delta) {
        if (state != RoomState.LOADING || !spawnCompleted) {
            return;
        }
        entryCountdown = Math.max(0f, entryCountdown - delta);
        if (entryCountdown <= 0f) {
            state = RoomState.ACTIVE;
        }
    }

    public boolean onEnemyDied(String eventRoomInstanceId, long enemyEntityId) {
        if (!this.roomInstanceId.equals(eventRoomInstanceId)) {
            return false;
        }
        if (state != RoomState.ACTIVE || !spawnCompleted) {
            return false;
        }
        if (!spawnedEnemyIds.contains(enemyEntityId)) {
            return false;
        }
        if (!defeatedEnemyIds.add(enemyEntityId)) {
            return false;
        }
        if (definition.type() == RoomType.NORMAL) {
            pendingEnemyKillGold += GOLD_PER_NORMAL_ENEMY;
        }
        return true;
    }

    public boolean canClear(boolean playerAlive) {
        return state == RoomState.ACTIVE
            && spawnCompleted
            && expectedEnemyCount > 0
            && defeatedEnemyIds.size() == expectedEnemyCount
            && playerAlive;
    }

    public RoomTickOutcome finishCombatTick(boolean playerAlive, CampaignSession campaign) {
        if (!playerAlive && (state == RoomState.ACTIVE || state == RoomState.LOADING
                || state == RoomState.PORTAL_READY)) {
            state = RoomState.FAILED;
            return RoomTickOutcome.PLAYER_FAILED;
        }
        if (state != RoomState.ACTIVE) {
            return RoomTickOutcome.NONE;
        }
        if (!canClear(true)) {
            return RoomTickOutcome.NONE;
        }

        state = RoomState.CLEARED;

        if (!rewardsGranted) {
            rewardsGranted = true;
            campaign.grantRoomClearRewards(definition, pendingEnemyKillGold);
        }

        if (definition.type() == RoomType.NORMAL) {
            campaign.recordClearedNormalRoom(definition.id());
            state = RoomState.PORTAL_READY;
            return RoomTickOutcome.NORMAL_CLEARED_OPEN_PORTAL;
        } else {
            if (definition.bossStoryId() != null && !definition.bossStoryId().isBlank()) {
                campaign.unlockStory(definition.bossStoryId());
            }
            state = RoomState.STORY;
            return RoomTickOutcome.BOSS_CLEARED_OPEN_STORY;
        }
    }

    public void onStoryFinished(CampaignSession campaign) {
        if (state != RoomState.STORY) {
            return;
        }
        if (definition.isFinalBossRoom()) {
            state = RoomState.VICTORY;
            campaign.markCampaignVictory();
        } else {
            state = RoomState.PORTAL_READY;
        }
    }

    public boolean markPortalPreparedOnce() {
        if (state != RoomState.PORTAL_READY || portalPrepared) {
            return false;
        }
        portalPrepared = true;
        return true;
    }

    public boolean beginTransition() {
        if (state != RoomState.PORTAL_READY) {
            return false;
        }
        state = RoomState.TRANSITIONING;
        return true;
    }

    public void dispose() {
        state = RoomState.DISPOSED;
    }

    public String getRoomInstanceId() { return roomInstanceId; }
    public RoomDefinition getDefinition() { return definition; }
    public RoomState getState() { return state; }
    public float getEntryCountdown() { return entryCountdown; }
    public boolean isSpawnCompleted() { return spawnCompleted; }
    public int getRemainingEnemyCount() {
        return Math.max(0, expectedEnemyCount - defeatedEnemyIds.size());
    }
    public Set<Long> getDefeatedEnemyIds() {
        return Collections.unmodifiableSet(defeatedEnemyIds);
    }

    public enum RoomTickOutcome {
        NONE,
        PLAYER_FAILED,
        NORMAL_CLEARED_OPEN_PORTAL,
        BOSS_CLEARED_OPEN_STORY
    }
}
