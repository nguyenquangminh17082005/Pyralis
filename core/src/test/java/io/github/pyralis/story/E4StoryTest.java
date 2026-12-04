package io.github.pyralis.story;

import static org.junit.jupiter.api.Assertions.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class E4StoryTest {
    @TempDir Path directory;
    private final StoryCatalog catalog = StoryCatalog.load();
    private SaveRepository saves() { return new SaveRepository(directory); }
    private CampaignSession campaign() {
        var profile = new ProfileDto(); profile.soulBalance = 20; profile.upgrades.get("fighter").hp = 1;
        var campaign = new CampaignSession(profile);
        var cp = campaign.startNewCampaign("fighter", "chapter_1", "c1_r1", "sword_bronze", new VitalsDto(125, 40, 100));
        assertTrue(saves().saveCheckpoint(profile, cp).success()); return campaign;
    }
    private RoomSession clear(CampaignSession campaign) {
        var room = new RoomSession(RoomCatalog.room(campaign.getCurrentRoomId()));
        var ids = java.util.stream.LongStream.range(10, 10 + room.getDefinition().enemies().size()).boxed().toList();
        room.completeSpawn(ids); room.updateLoadingCountdown(1);
        ids.forEach(id -> room.onEnemyDied(room.getRoomInstanceId(), id)); room.finishCombatTick(true, campaign); return room;
    }
    private void next(CampaignSession campaign, RoomSession room) {
        var def = room.getDefinition();
        var context = new TransitionContext(campaign.getCampaignId(), def.id(), def.chapterId(), def.nextRoomId(),
                def.nextChapterId() == null ? def.chapterId() : def.nextChapterId(), false);
        assertTrue(new CampaignTransactions(saves()).advance(campaign, room, context).success());
    }
    private RoomSession boss(CampaignSession campaign) {
        for (int i = 0; i < 3; i++) next(campaign, clear(campaign)); return clear(campaign);
    }
    @Test void everyBossMapsToOneAuthoredNonemptyMemory() {
        assertEquals(3, catalog.all().size());
        for (int chapter = 1; chapter <= 3; chapter++) {
            var room = RoomCatalog.room("c" + chapter + "_r4"); var story = catalog.story(room.bossStoryId());
            assertEquals(room.chapterId(), story.chapterId()); assertEquals(room.enemies().getFirst().definitionId(), story.bossId());
            assertTrue(story.text().contains("\n\n")); assertFalse(story.text().contains("TODO"));
        }
        assertThrows(IllegalArgumentException.class, () -> catalog.story("unknown"));
    }
    @Test void playbackUsesMeasuredHeightAnd24PixelsPerSecondAndPauses() {
        var playback = new StoryPlayback(false); playback.configure(400, 400); assertFalse(playback.scrolling());
        playback.configure(401, 400); assertTrue(playback.scrolling()); playback.advance(2); assertEquals(48, playback.offset());
        playback.pause(); playback.advance(100); assertEquals(48, playback.offset());
        playback.togglePause(); playback.advance(100); assertEquals(801, playback.offset()); assertTrue(playback.finished());
        playback.advance(100); assertEquals(801, playback.offset());
    }
    @Test void replayDoesNotAutoScrollOrAdvanceAnyCampaign() {
        var playback = new StoryPlayback(true); playback.configure(900, 400); playback.advance(100); assertEquals(0, playback.offset());
        playback.seek(1000); assertEquals(500, playback.offset()); playback.seek(-10); assertEquals(0, playback.offset());
    }
    @Test void saveBeforeDisplayPersistsUnlockWithoutBankingAndSkipKeepsIt() {
        var campaign = campaign(); var room = boss(campaign);
        var service = new BossStoryService(campaign, room, saves(), catalog);
        assertTrue(service.prepare().success()); assertEquals(RoomState.STORY, room.getState());
        var saved = saves().load().data(); assertTrue(saved.profile.unlockedStoryIds.contains("memory_01"));
        assertEquals(20, saved.profile.soulBalance); assertEquals(32, campaign.getSoulsEarnedInChapter());
        assertEquals("c1_r1", saved.checkpoint.entryRoomId); assertEquals(0, saved.checkpoint.gold);
        assertTrue(service.finish().success()); assertFalse(service.finish().success());
        assertTrue(saves().load().data().profile.seenStoriesByClass.fighter.contains("memory_01"));
        assertTrue(saves().load().data().profile.seenStoriesByClass.mage.isEmpty());
        assertEquals(RoomState.PORTAL_READY, room.getState()); assertEquals("chapter_1", campaign.getCurrentChapterId());
        assertTrue(campaign.isShopUnlocked()); assertEquals(286, campaign.getGold());
        assertTrue(new JournalService(new SaveRepository(directory), catalog).replay("memory_01").text().length() > 0);
    }
    @Test void journalLockedReadAndRepeatedReplayNeverWriteSaveOrChangeWallet() throws Exception {
        var campaign = campaign(); var journal = new JournalService(saves(), catalog);
        assertTrue(journal.snapshot().entries().stream().noneMatch(JournalService.Entry::unlocked));
        assertThrows(IllegalStateException.class, () -> journal.replay("memory_01"));
        var room = boss(campaign); assertTrue(new BossStoryService(campaign, room, saves(), catalog).prepare().success());
        String before = Files.readString(directory.resolve("save.json"));
        for (int i = 0; i < 5; i++) { journal.snapshot(); journal.replay("memory_01"); }
        assertEquals(before, Files.readString(directory.resolve("save.json")));
        assertEquals(20, campaign.getProfileSnapshot().soulBalance); assertEquals(32, campaign.getSoulsEarnedInChapter());
        campaign.retryChapter(); assertTrue(campaign.getProfileSnapshot().unlockedStoryIds.contains("memory_01"));
    }
    @Test void failedUnlockSaveBlocksFinishAndRetryDoesNotDuplicateReward() {
        var campaign = campaign(); var room = boss(campaign); boolean[] fail = {true};
        var repository = new SaveRepository(directory) {
            @Override public synchronized SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto cp) {
                return fail[0] ? new SaveResult(false, "FIXTURE_IO", "failed") : super.saveCheckpoint(profile, cp);
            }
        };
        var service = new BossStoryService(campaign, room, repository, catalog);
        assertFalse(service.prepare().success()); assertFalse(service.finish().success()); assertEquals(RoomState.STORY, room.getState());
        assertFalse(saves().load().data().profile.unlockedStoryIds.contains("memory_01"));
        fail[0] = false; assertTrue(service.prepare().success()); assertTrue(service.finish().success());
        assertEquals(286, campaign.getGold()); assertEquals(32, campaign.getSoulsEarnedInChapter()); assertEquals(20, saves().load().data().profile.soulBalance);
    }
    @Test void finalReadThenVictoryBanksOnceAndJournalPreservesCompletedSave() throws Exception {
        var campaign = campaign(); RoomSession finalBoss = null;
        for (int chapter = 1; chapter <= 3; chapter++) {
            var room = boss(campaign); var story = new BossStoryService(campaign, room, saves(), catalog);
            assertTrue(story.prepare().success()); assertTrue(story.finish().success());
            if (chapter < 3) next(campaign, room); else { finalBoss = room; assertFalse(story.finish().success()); }
        }
        assertEquals(RoomState.VICTORY, finalBoss.getState()); var saved = saves().load().data();
        assertEquals(120, saved.profile.soulBalance); assertTrue(saved.profile.completedGame); assertNull(saved.checkpoint);
        assertEquals(1, saved.profile.upgrades.get("fighter").hp);
        String before = Files.readString(directory.resolve("save.json"));
        var journal = new JournalService(saves(), catalog); catalog.all().forEach(story -> journal.replay(story.id()));
        assertEquals(before, Files.readString(directory.resolve("save.json")));
        var newCampaign = new CampaignSession(saved.profile);
        newCampaign.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", new VitalsDto(85, 100, 80));
        assertEquals(3, newCampaign.getProfileSnapshot().unlockedStoryIds.size()); assertEquals(120, newCampaign.getProfileSnapshot().soulBalance);
    }
    @Test void staleRoomCannotOpenStoryAfterRetry() {
        var campaign = campaign(); var oldBoss = boss(campaign); campaign.retryChapter();
        var service = new BossStoryService(campaign, oldBoss, saves(), catalog); assertFalse(service.prepare().success());
    }
    @Test void oldCampaignCannotWriteStoryOverANewCampaignCheckpoint() {
        var oldCampaign = campaign(); var oldBoss = boss(oldCampaign);
        var replacement = new CampaignSession(new ProfileDto());
        var checkpoint = replacement.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", new VitalsDto(85, 100, 80));
        assertTrue(saves().saveCheckpoint(replacement.getProfileSnapshot(), checkpoint).success());
        assertFalse(new BossStoryService(oldCampaign, oldBoss, saves(), catalog).prepare().success());
        assertEquals(replacement.getCampaignId(), saves().load().data().checkpoint.campaignId);
        assertTrue(saves().load().data().profile.unlockedStoryIds.isEmpty());
    }
    @Test void unreadableJournalReportsLockedWithoutReplacingTheFile() throws Exception {
        Files.writeString(directory.resolve("save.json"), "broken");
        var journal = new JournalService(saves(), catalog); var snapshot = journal.snapshot();
        assertFalse(snapshot.message().isBlank()); assertTrue(snapshot.entries().stream().noneMatch(JournalService.Entry::unlocked));
        assertThrows(IllegalStateException.class, () -> journal.replay("memory_03"));
        assertEquals("broken", Files.readString(directory.resolve("save.json")));
    }
}
