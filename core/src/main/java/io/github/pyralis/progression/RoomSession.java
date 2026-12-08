package io.github.pyralis.progression;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class RoomSession {
    public static final float ENTRY_COUNTDOWN_SECONDS = 0.8f;

    private final String roomInstanceId;
    private final RoomDefinition definition;
    private String campaignId;
    private final Set<Long> spawnedEnemyIds = new HashSet<>();
    private final Set<Long> defeatedEnemyIds = new HashSet<>();

    private RoomState state = RoomState.LOADING;
    private float entryCountdown = ENTRY_COUNTDOWN_SECONDS;
    private boolean spawnCompleted = false;
    private int expectedEnemyCount = 0;
    private final java.util.Map<Long, Boolean> bossById = new java.util.LinkedHashMap<>();
    private final Set<Long> rewardedIds = new HashSet<>();
    private final java.util.List<RewardEvent> rewardEvents = new java.util.ArrayList<>();
    public record RewardEvent(String id, long entityId, int gold, int souls) {}
    public java.util.List<RewardEvent> drainRewardEvents() {
        var result = java.util.List.copyOf(rewardEvents); rewardEvents.clear(); return result;
    }
    private boolean rewardsGranted = false;
    private boolean portalPrepared = false;

    public RoomSession(RoomDefinition definition) { this(definition,null); }
    public RoomSession(RoomDefinition definition, String campaignId) {
        this.campaignId = campaignId;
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
        int spawnIndex = 0;
        for (long id : runtimeEnemyEntityIds) bossById.put(id, definition.enemies().get(spawnIndex++).isBoss());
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
        return true;
    }

    public boolean canClear(boolean playerAlive) {
        return state == RoomState.ACTIVE
            && spawnCompleted
            && expectedEnemyCount > 0
            && defeatedEnemyIds.size() == expectedEnemyCount
            && playerAlive;
    }

    public boolean matchesCampaign(CampaignSession campaign) {
        return campaign != null && campaign.getCampaignId() != null
                && definition.id().equals(campaign.getCurrentRoomId()) && definition.chapterId().equals(campaign.getCurrentChapterId())
                && (campaignId == null || campaignId.equals(campaign.getCampaignId()));
    }
    public RoomTickOutcome finishCombatTick(boolean playerAlive, CampaignSession campaign) {
        if (!matchesCampaign(campaign)) return RoomTickOutcome.NONE;
        if (campaignId == null) campaignId = campaign.getCampaignId();
        if (!playerAlive && (state == RoomState.ACTIVE || state == RoomState.LOADING
                || state == RoomState.PORTAL_READY)) {
            state = RoomState.FAILED;
            return RoomTickOutcome.PLAYER_FAILED;
        }
        if (state != RoomState.ACTIVE) {
            return RoomTickOutcome.NONE;
        }
        var catalog = io.github.pyralis.economy.EconomyData.catalog();
        for (long id : defeatedEnemyIds) {
            if (!rewardedIds.add(id)) continue;
            boolean boss = bossById.get(id);
            String rewardId = roomInstanceId + ":" + id;
            if (campaign.creditReward(rewardId, catalog.gold(boss), catalog.souls(boss)))
                rewardEvents.add(new RewardEvent(rewardId, id, catalog.gold(boss), catalog.souls(boss)));
        }
        if (!canClear(true)) {
            return RoomTickOutcome.NONE;
        }

        state = RoomState.CLEARED;

        if (!rewardsGranted) {
            rewardsGranted = true;
            int clearBonus = campaign.grantRoomClearRewards(definition);
            if (clearBonus > 0) rewardEvents.add(new RewardEvent(roomInstanceId + ":clear", 0, clearBonus, 0));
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
        if (state != RoomState.STORY || !matchesCampaign(campaign)) {
            return;
        }
        if (definition.isFinalBossRoom()) {
            state = RoomState.VICTORY;
            // Final Soul bank/completedGame save is committed by CampaignTransactions, not this view state.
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
