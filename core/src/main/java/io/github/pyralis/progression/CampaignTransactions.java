package io.github.pyralis.progression;

import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.persistence.SaveRepository;

/** Save first, then publish state: failed writes leave wallet, pending Soul and source room intact. */
public final class CampaignTransactions {
    private final SaveRepository repository;
    public CampaignTransactions(SaveRepository repository) { this.repository = repository; }
    public SaveRepository.SaveResult advance(CampaignSession campaign, RoomSession room, TransitionContext context) {
        if (campaign == null || room == null || context == null || !room.matchesCampaign(campaign)
                || room.getState() != RoomState.PORTAL_READY || !room.getDefinition().id().equals(context.sourceRoomId()))
            return failure("Phòng nguồn không còn sẵn sàng.");
        synchronized (repository) {
            var staged = campaign.fork();
            try {
                var loaded = repository.load();
                if (loaded.data() == null || loaded.data().checkpoint == null
                        || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                        || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId))
                    return failure("Checkpoint đã thay đổi hoặc không đọc được.");
                mergeLatestProfile(staged, loaded.data().profile);
                if (context.isCrossChapter()) staged.bankPendingSouls();
                var checkpoint = staged.advanceToDestination(context,
                        MetaStats.fullVitals(staged.getCharacterId(), staged.getProfileSnapshot()));
                if (context.isCrossChapter()) {
                    var saved = repository.saveCheckpoint(staged.getProfileSnapshot(), checkpoint);
                    if (!saved.success()) return saved;
                }
                campaign.adopt(staged); room.beginTransition();
                return new SaveRepository.SaveResult(true, "OK", "Đã chuyển phòng.");
            } catch (IllegalArgumentException | IllegalStateException | ArithmeticException error) { return failure("Không thể chuyển phòng: " + error.getMessage()); }
        }
    }
    public SaveRepository.SaveResult finishVictory(CampaignSession campaign, RoomSession room) {
        if (campaign == null || room == null || !room.matchesCampaign(campaign)
                || room.getState() != RoomState.STORY || !room.getDefinition().isFinalBossRoom()) return failure("Chưa hoàn tất boss cuối.");
        synchronized (repository) {
            var loaded = repository.load();
            if (loaded.data() == null || loaded.data().checkpoint == null
                    || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                    || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId)) return failure("Checkpoint thắng không hợp lệ.");
            var staged = campaign.fork();
            mergeLatestProfile(staged, loaded.data().profile);
            staged.bankPendingSouls(); staged.markCampaignVictory();
            var saved = repository.saveCheckpoint(staged.getProfileSnapshot(), null);
            if (saved.success()) { campaign.adopt(staged); room.onStoryFinished(campaign); }
            return saved;
        }
    }
    public SaveRepository.SaveResult saveStory(CampaignSession campaign) {
        synchronized (repository) {
            var loaded = repository.load();
            if (loaded.data() == null) return failure(loaded.messageVi());
            if (loaded.data().checkpoint == null || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                    || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId))
                return failure("Checkpoint của ký ức đã thay đổi. Hãy tải lại chiến dịch.");
            var profile = loaded.data().profile.deepCopy();
            profile.unlockedStoryIds.addAll(campaign.getProfileSnapshot().unlockedStoryIds);
            var saved = repository.saveCheckpoint(profile, loaded.data().checkpoint);
            if (saved.success()) campaign.replaceProfile(profile);
            return saved;
        }
    }
    private void mergeLatestProfile(CampaignSession staged, io.github.pyralis.persistence.SaveDtos.ProfileDto latest) {
        var profile = latest.deepCopy();
        profile.unlockedStoryIds.addAll(staged.getProfileSnapshot().unlockedStoryIds);
        staged.replaceProfile(profile);
    }
    private SaveRepository.SaveResult failure(String message) { return new SaveRepository.SaveResult(false, "INVALID_TRANSITION", message); }
}
