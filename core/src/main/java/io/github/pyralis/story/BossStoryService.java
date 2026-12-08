package io.github.pyralis.story;

import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.persistence.SaveRepository.SaveResult;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.progression.CampaignTransactions;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.progression.RoomSession;
import io.github.pyralis.progression.RoomState;
import io.github.pyralis.progression.RoomType;
import io.github.pyralis.story.StoryCatalog.Story;

import java.util.Objects;

/**
 * D4.1 & D4.2: Quan ly unlock (Nhat ky chung) va trang thai da xem rieng theo class.
 * - Lan dau cua class: shouldShowReader() == true -> E mo reader; ket thuc/bo qua goi finish() de luu seen.
 * - Lan sau cung class: shouldShowReader() == false -> E goi autoSkipIfAlreadySeen() de bo qua reader
 *   nhung van chay dung luong source shop (Boss 1/2) hoac final victory (Boss 3), khong bank Soul som.
 * - Neu luu loi -> giu state STORY de E hien nut thu lai, khong tu di tiep.
 */
public class BossStoryService {
    private final CampaignSession campaign;
    private final RoomSession room;
    private final CampaignTransactions transactions;
    private final StoryCatalog catalog;
    private boolean prepared = false;

    public BossStoryService(
        CampaignSession campaign,
        RoomSession room,
        SaveRepository repository,
        StoryCatalog catalog
    ) {
        this.campaign = Objects.requireNonNull(campaign, "campaign cannot be null");
        this.room = Objects.requireNonNull(room, "room cannot be null");
        this.transactions = new CampaignTransactions(Objects.requireNonNull(repository, "repository cannot be null"));
        this.catalog = Objects.requireNonNull(catalog, "catalog cannot be null");
    }

    public Story story() {
        String storyId = room.getDefinition().bossStoryId();
        return storyId != null ? catalog.story(storyId) : null;
    }

    public boolean shouldShowReader() {
        Story s = story();
        return s != null && !campaign.hasSeenStoryForCurrentClass(s.id());
    }

    public boolean isAlreadySeenByCurrentClass() {
        return !shouldShowReader();
    }

    private boolean valid() {
        if (room.getState() != RoomState.STORY) return false;
        RoomDefinition def = room.getDefinition();
        if (def.type() != RoomType.BOSS) return false;
        if (!def.id().equals(campaign.getCurrentRoomId())
            || !def.chapterId().equals(campaign.getCurrentChapterId())) {
            return false;
        }
        Story s = story();
        if (s == null || !s.chapterId().equals(campaign.getCurrentChapterId())) return false;
        if (def.enemies().isEmpty() || !s.bossId().equals(def.enemies().get(0).definitionId())) {
            return false;
        }
        return campaign.getProfileSnapshot().unlockedStoryIds.contains(s.id());
    }

    public SaveResult prepare() {
        if (!valid()) {
            return failure();
        }
        if (prepared) {
            return new SaveResult(true, "OK", "Ký ức đã được lưu.");
        }
        SaveResult saved = transactions.saveStory(campaign);
        prepared = saved.success();
        return saved;
    }

    public SaveResult finish() {
        SaveResult prep = prepare();
        if (!prep.success()) {
            return prep;
        }

        if (room.getDefinition().isFinalBossRoom()) {
            return transactions.finishVictory(campaign, room);
        }

        Story s = story();
        if (!campaign.hasSeenStoryForCurrentClass(s.id())) {
            SaveResult savedSeen = transactions.saveStorySeen(campaign, s.id());
            if (!savedSeen.success()) {
                return savedSeen;
            }
        }

        room.onStoryFinished(campaign);
        return new SaveResult(true, "OK", "Tiếp tục hành trình.");
    }

    public SaveResult autoSkipIfAlreadySeen() {
        if (shouldShowReader()) {
            return prepare();
        }
        SaveResult prep = prepare();
        if (!prep.success()) {
            return prep;
        }
        return finish();
    }

    private SaveResult failure() {
        return new SaveResult(false, "INVALID_STORY", "Ký ức không thuộc phòng boss đang hoàn tất.");
    }
}
