package io.github.pyralis.story;

import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.*;

/** Saves the unlock before display. Replay has a separate read-only service. */
public final class BossStoryService {
    private final CampaignSession campaign;
    private final RoomSession room;
    private final CampaignTransactions transactions;
    private final StoryCatalog catalog;
    private boolean prepared;
    public BossStoryService(CampaignSession campaign, RoomSession room, SaveRepository saves, StoryCatalog catalog) {
        this.campaign = campaign; this.room = room; this.transactions = new CampaignTransactions(saves); this.catalog = catalog;
    }
    public StoryCatalog.Story story() { return catalog.story(room.getDefinition().bossStoryId()); }
    private boolean valid() {
        return room.getState() == RoomState.STORY && room.getDefinition().type() == RoomType.BOSS
                && room.getDefinition().id().equals(campaign.getCurrentRoomId())
                && room.getDefinition().chapterId().equals(campaign.getCurrentChapterId())
                && story().chapterId().equals(campaign.getCurrentChapterId())
                && story().bossId().equals(room.getDefinition().enemies().getFirst().definitionId())
                && campaign.getProfileSnapshot().unlockedStoryIds.contains(story().id());
    }
    public SaveRepository.SaveResult prepare() {
        if (!valid()) return failure();
        if (prepared) return new SaveRepository.SaveResult(true, "OK", "Ký ức đã được lưu.");
        var saved = transactions.saveStory(campaign); prepared = saved.success(); return saved;
    }
    public SaveRepository.SaveResult finish() {
        var saved = prepare();
        if (!saved.success()) return saved;
        if (room.getDefinition().isFinalBossRoom()) return transactions.finishVictory(campaign, room);
        room.onStoryFinished(campaign);
        return new SaveRepository.SaveResult(true, "OK", "Tiếp tục hành trình.");
    }
    private SaveRepository.SaveResult failure() { return new SaveRepository.SaveResult(false, "INVALID_STORY", "Ký ức không thuộc phòng boss đang hoàn tất."); }
}
