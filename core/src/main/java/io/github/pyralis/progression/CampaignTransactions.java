package io.github.pyralis.progression;

import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.persistence.SaveRepository.LoadResult;
import io.github.pyralis.persistence.SaveRepository.SaveResult;

import java.util.Objects;

/**
 * D4.2: Giao dich chuyen phong, luu ky uc/seen theo class va thang cuoi.
 * - Hop nhat profile moi nhat tu dia de chong stale profile ghi de vi Soul hoac rank moi.
 * - Luu truyen/seen KHONG bank Manh Hon tam; chi bank khi chuyen chapter hoac thang cuoi.
 */
public class CampaignTransactions {
    private final SaveRepository repository;

    public CampaignTransactions(SaveRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
    }

    public SaveResult advance(CampaignSession campaign, RoomSession room, TransitionContext context) {
        if (campaign == null || room == null || context == null
            || !room.matchesCampaign(campaign)
            || room.getState() != RoomState.PORTAL_READY
            || !room.getDefinition().id().equals(context.sourceRoomId())) {
            return failure("Phòng nguồn không còn sẵn sàng.");
        }

        synchronized (repository) {
            try {
                CampaignSession staged = campaign.fork();
                LoadResult loaded = repository.load();
                if (loaded.data() == null || loaded.data().checkpoint == null
                    || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                    || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId)) {
                    return failure("Checkpoint đã thay đổi hoặc không đọc được.");
                }

                mergeLatestProfile(staged, loaded.data().profile);
                if (context.isCrossChapter()) {
                    staged.bankPendingSouls();
                }

                VitalsDto fullVitals = MetaStats.fullVitals(staged.getCharacterId(), staged.getProfileSnapshot());
                CheckpointDto nextCheckpoint = staged.advanceToDestination(context, fullVitals);

                if (context.isCrossChapter()) {
                    SaveResult saved = repository.saveCheckpoint(staged.getProfileSnapshot(), nextCheckpoint);
                    if (!saved.success()) {
                        return saved;
                    }
                }

                campaign.adopt(staged);
                room.beginTransition();
                return new SaveResult(true, "OK", "Đã chuyển phòng.");
            } catch (RuntimeException e) {
                return failure("Không thể chuyển phòng: " + e.getMessage());
            }
        }
    }

    public SaveResult finishVictory(CampaignSession campaign, RoomSession room) {
        if (campaign == null || room == null
            || !room.matchesCampaign(campaign)
            || room.getState() != RoomState.STORY
            || !room.getDefinition().isFinalBossRoom()) {
            return failure("Chưa hoàn tất boss cuối.");
        }

        synchronized (repository) {
            LoadResult loaded = repository.load();
            if (loaded.data() == null || loaded.data().checkpoint == null
                || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId)) {
                return failure("Checkpoint thắng không hợp lệ.");
            }

            CampaignSession staged = campaign.fork();
            mergeLatestProfile(staged, loaded.data().profile);
            String storyId = room.getDefinition().bossStoryId();
            if (storyId != null && !storyId.isBlank()) {
                staged.unlockStory(storyId);
                staged.markStorySeenForCurrentClass(storyId);
            }
            staged.bankPendingSouls();
            staged.markCampaignVictory();

            SaveResult saved = repository.saveCheckpoint(staged.getProfileSnapshot(), null);
            if (saved.success()) {
                campaign.adopt(staged);
                room.onStoryFinished(campaign);
            }
            return saved;
        }
    }

    public SaveResult saveStory(CampaignSession campaign) {
        synchronized (repository) {
            LoadResult loaded = repository.load();
            if (loaded.data() == null) {
                return failure(loaded.messageVi());
            }
            if (loaded.data().checkpoint == null
                || !campaign.getCampaignId().equals(loaded.data().checkpoint.campaignId)
                || !campaign.getCurrentChapterId().equals(loaded.data().checkpoint.chapterId)) {
                return failure("Checkpoint của ký ức đã thay đổi. Hãy tải lại chiến dịch.");
            }

            ProfileDto merged = loaded.data().profile.deepCopy();
            ProfileDto local = campaign.getProfileSnapshot();
            merged.unlockedStoryIds.addAll(local.unlockedStoryIds);
            merged.mergeSeenStoriesFrom(local);

            SaveResult saved = repository.saveCheckpoint(merged, loaded.data().checkpoint);
            if (saved.success()) {
                campaign.replaceProfile(merged);
            }
            return saved;
        }
    }

    public SaveResult saveStorySeen(CampaignSession campaign, String storyId) {
        if (campaign == null || storyId == null || storyId.isBlank()) {
            return failure("Checkpoint của ký ức đã thay đổi. Hãy tải lại chiến dịch.");
        }
        CampaignSession staged = campaign.fork();
        staged.unlockStory(storyId);
        staged.markStorySeenForCurrentClass(storyId);
        SaveResult saved = saveStory(staged);
        if (saved.success()) {
            campaign.replaceProfile(staged.getProfileSnapshot());
        }
        return saved;
    }

    private void mergeLatestProfile(CampaignSession staged, ProfileDto diskProfile) {
        ProfileDto merged = diskProfile.deepCopy();
        ProfileDto local = staged.getProfileSnapshot();
        merged.unlockedStoryIds.addAll(local.unlockedStoryIds);
        merged.mergeSeenStoriesFrom(local);
        staged.replaceProfile(merged);
    }

    private SaveResult failure(String messageVi) {
        return new SaveResult(false, "INVALID_TRANSITION", messageVi);
    }
}
