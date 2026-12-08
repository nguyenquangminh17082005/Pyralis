package io.github.pyralis.progression;

import io.github.pyralis.economy.EconomyCatalog.Track;
import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.economy.UpgradeService;
import io.github.pyralis.persistence.SaveDtos;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.persistence.SaveRepository.LoadResult;
import io.github.pyralis.persistence.SaveRepository.LoadStatus;
import io.github.pyralis.persistence.SaveRepository.SaveResult;
import io.github.pyralis.story.BossStoryService;
import io.github.pyralis.story.JournalService;
import io.github.pyralis.story.StoryCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartDPhase4Test {

    @Test
    void d4_1_migratesSchemaV2ToV3WithEmptySeenPerClassAndKeepsSharedJournal(@TempDir Path tempDir) throws Exception {
        String legacyV2 = """
            {
              "schemaVersion": 2,
              "profile": {
                "soulBalance": 75,
                "upgrades": {
                  "fighter": { "hp": 2, "power": 1, "mana": 0, "skillDamage": 1 },
                  "mage": { "hp": 0, "power": 0, "mana": 1, "skillDamage": 0 }
                },
                "unlockedStoryIds": ["memory_01", "memory_02"],
                "completedGame": false
              },
              "checkpoint": null
            }
            """;
        Files.writeString(tempDir.resolve("save.json"), legacyV2, StandardCharsets.UTF_8);

        SaveRepository repo = new SaveRepository(tempDir);
        LoadResult loaded = repo.load();

        assertEquals(LoadStatus.LOADED_MAIN, loaded.status());
        assertNotNull(loaded.data());
        assertEquals(SaveDtos.CURRENT_SCHEMA_VERSION, loaded.data().schemaVersion);
        assertEquals(75, loaded.data().profile.soulBalance);
        assertEquals(2, loaded.data().profile.upgrades.get("fighter").rank(Track.HP));
        assertEquals(1, loaded.data().profile.upgrades.get("mage").rank(Track.MANA));
        assertTrue(loaded.data().profile.unlockedStoryIds.contains("memory_01"));
        assertTrue(loaded.data().profile.unlockedStoryIds.contains("memory_02"));

        // Save cu khong biet class nao da xem -> seen rong cho ca 2 class
        assertTrue(loaded.data().profile.seenStoriesFor("fighter").isEmpty());
        assertTrue(loaded.data().profile.seenStoriesFor("mage").isEmpty());

        // Nhat ky chung van thay du ky uc da mo khoa
        JournalService journal = new JournalService(repo, StoryCatalog.load());
        long unlockedCount = journal.snapshot().entries().stream().filter(JournalService.Entry::unlocked).count();
        assertEquals(2, unlockedCount);
    }

    @Test
    void d4_2_perClassSeenFlowDoesNotBankSoulsSupportsRetryAndPreventsStaleOverwrite(@TempDir Path tempDir) throws Exception {
        SaveRepository repo = new SaveRepository(tempDir);
        StoryCatalog stories = StoryCatalog.load();

        ProfileDto initial = new ProfileDto();
        initial.soulBalance = 50;
        CampaignSession fighterRun = new CampaignSession(initial);
        CheckpointDto cp1 = fighterRun.startNewCampaign(
            "fighter", "chapter_1", "c1_r1", "sword_bronze", MetaStats.fullVitals("fighter", initial)
        );
        assertTrue(repo.saveCheckpoint(fighterRun.getProfileSnapshot(), cp1).success());

        // Di qua r1 -> r2 -> r3 -> r4 (Boss 1) de dat trang thai STORY
        advanceNormalRoom(fighterRun, "c1_r1");
        advanceNormalRoom(fighterRun, "c1_r2");
        advanceNormalRoom(fighterRun, "c1_r3");
        RoomSession boss1Room = clearBossRoom(fighterRun, "c1_r4", 5001L);
        assertEquals(RoomState.STORY, boss1Room.getState());
        int pendingSoulsBeforeStory = fighterRun.getSoulsEarnedInChapter();
        assertTrue(pendingSoulsBeforeStory > 0);

        BossStoryService bossStory = new BossStoryService(fighterRun, boss1Room, repo, stories);
        assertTrue(bossStory.shouldShowReader(), "Lan dau fighter phai mo reader");
        assertTrue(bossStory.prepare().success());

        // Gia lap vi/rank tren dia da moi hon (stale profile check)
        UpgradeService menuUpgrade = new UpgradeService(repo, () -> true);
        assertTrue(menuUpgrade.purchase("mage", Track.MANA, 0).success());
        int diskSoulsAfterUpgrade = repo.load().data().profile.soulBalance;
        assertEquals(40, diskSoulsAfterUpgrade);

        // Gia lap loi ghi file khi bam ket thuc/bo qua truyen -> giu state STORY de thu lai
        Path blocker = Files.createDirectory(tempDir.resolve("save.json.tmp"));
        SaveResult failFinish = bossStory.finish();
        assertFalse(failFinish.success());
        assertEquals(RoomState.STORY, boss1Room.getState());
        Files.deleteIfExists(blocker);

        // Thu lai thanh cong -> luu seen cho fighter, KHONG bank Soul tam, khong ghi de vi/rank moi cua mage
        SaveResult okFinish = bossStory.finish();
        assertTrue(okFinish.success());
        assertEquals(RoomState.PORTAL_READY, boss1Room.getState());
        assertEquals(pendingSoulsBeforeStory, fighterRun.getSoulsEarnedInChapter(), "Luu seen khong duoc bank Soul");

        ProfileDto savedProfile = repo.load().data().profile;
        assertEquals(diskSoulsAfterUpgrade, savedProfile.soulBalance, "Khong duoc ghi de vi Soul moi tren dia");
        assertEquals(1, savedProfile.upgrades.get("mage").rank(Track.MANA), "Khong duoc ghi de rank moi tren dia");
        assertTrue(savedProfile.hasSeenStory("fighter", "memory_01"));
        assertFalse(savedProfile.hasSeenStory("mage", "memory_01"), "Mage chua xem nen van phai mo reader");

        // Lan choi thu hai cung class fighter -> autoSkipIfAlreadySeen bo qua reader va mo PORTAL_READY (source shop)
        CampaignSession fighterRun2 = new CampaignSession(savedProfile);
        CheckpointDto cp2 = fighterRun2.startNewCampaign(
            "fighter", "chapter_1", "c1_r1", "sword_bronze", MetaStats.fullVitals("fighter", savedProfile)
        );
        assertTrue(repo.saveCheckpoint(fighterRun2.getProfileSnapshot(), cp2).success());
        advanceNormalRoom(fighterRun2, "c1_r1");
        advanceNormalRoom(fighterRun2, "c1_r2");
        advanceNormalRoom(fighterRun2, "c1_r3");
        RoomSession boss1Again = clearBossRoom(fighterRun2, "c1_r4", 5002L);

        BossStoryService secondStory = new BossStoryService(fighterRun2, boss1Again, repo, stories);
        assertFalse(secondStory.shouldShowReader(), "Fighter da xem memory_01 -> tu bo qua reader");
        assertTrue(secondStory.autoSkipIfAlreadySeen().success());
        assertEquals(RoomState.PORTAL_READY, boss1Again.getState(), "Auto skip van mo cong/source shop");
        assertEquals(diskSoulsAfterUpgrade, repo.load().data().profile.soulBalance, "Auto skip khong bank Soul som");

        // Mage choi lan dau van phai mo reader du Journal chung da unlock memory_01
        CampaignSession mageRun = new CampaignSession(repo.load().data().profile);
        CheckpointDto cpMage = mageRun.startNewCampaign(
            "mage", "chapter_1", "c1_r1", "staff_bronze", MetaStats.fullVitals("mage", savedProfile)
        );
        assertTrue(repo.saveCheckpoint(mageRun.getProfileSnapshot(), cpMage).success());
        advanceNormalRoom(mageRun, "c1_r1");
        advanceNormalRoom(mageRun, "c1_r2");
        advanceNormalRoom(mageRun, "c1_r3");
        RoomSession mageBoss1 = clearBossRoom(mageRun, "c1_r4", 5003L);
        BossStoryService mageStory = new BossStoryService(mageRun, mageBoss1, repo, stories);
        assertTrue(mageStory.shouldShowReader(), "Mage lan dau gap Boss 1 van phai mo reader");
    }

    @Test
    void d4_3_expandedRosterCountsRewardsAndCheckpointRollback() {
        RoomCatalog.ChapterIncome c1 = RoomCatalog.expectedChapterIncome(1, true);
        RoomCatalog.ChapterIncome c2 = RoomCatalog.expectedChapterIncome(2, true);
        RoomCatalog.ChapterIncome c3 = RoomCatalog.expectedChapterIncome(3, true);

        assertEquals(22, c1.normalMobCount());
        assertEquals(286, c1.totalGoldBeforeSpend());
        assertEquals(32, c1.totalSouls());

        assertEquals(23, c2.normalMobCount());
        assertEquals(294, c2.totalGoldBeforeSpend());
        assertEquals(33, c2.totalSouls());

        assertEquals(25, c3.normalMobCount());
        assertEquals(310, c3.totalGoldBeforeSpend());
        assertEquals(35, c3.totalSouls());

        // Kiem tra spawn/death/clear phong 9 quai (c3_r3) + chong thuong lap + rollback checkpoint
        ProfileDto profile = new ProfileDto();
        CampaignSession session = new CampaignSession(profile);
        session.startNewCampaign("fighter", "chapter_3", "c3_r1", "sword_bronze", MetaStats.fullVitals("fighter", profile));

        RoomDefinition c3r1 = RoomCatalog.roomWithPhase4Roster("c3_r1");
        assertEquals(8, c3r1.enemies().size());
        RoomSession r1 = new RoomSession(c3r1, session.getCampaignId());
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) ids.add(8000L + i);
        r1.completeSpawn(ids);
        r1.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);
        for (Long id : ids) {
            assertTrue(r1.onEnemyDied(r1.getRoomInstanceId(), id));
            assertFalse(r1.onEnemyDied(r1.getRoomInstanceId(), id), "Khong dem chet lap");
        }
        assertEquals(RoomSession.RoomTickOutcome.NORMAL_CLEARED_OPEN_PORTAL, r1.finishCombatTick(true, session));
        assertEquals(8 * 8 + 10, session.getGold());
        assertEquals(8, session.getSoulsEarnedInChapter());

        // Retry chapter -> hoan nguyen dung checkpoint dau chapter
        session.retryChapter();
        assertEquals(0, session.getGold());
        assertEquals(0, session.getSoulsEarnedInChapter());
        assertTrue(session.getClearedNormalRoomIds().isEmpty());
    }

    private static void advanceNormalRoom(CampaignSession session, String roomId) {
        RoomDefinition def = RoomCatalog.room(roomId);
        RoomSession rs = new RoomSession(def, session.getCampaignId());
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < def.enemies().size(); i++) ids.add(1000L + i);
        rs.completeSpawn(ids);
        rs.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);
        for (Long id : ids) rs.onEnemyDied(rs.getRoomInstanceId(), id);
        assertEquals(RoomSession.RoomTickOutcome.NORMAL_CLEARED_OPEN_PORTAL, rs.finishCombatTick(true, session));
        TransitionContext ctx = new TransitionContext(
            session.getCampaignId(), def.id(), def.chapterId(), def.nextRoomId(), def.chapterId(), false
        );
        session.advanceToDestination(ctx, null);
    }

    private static RoomSession clearBossRoom(CampaignSession session, String bossRoomId, long bossEntityId) {
        RoomDefinition def = RoomCatalog.room(bossRoomId);
        RoomSession rs = new RoomSession(def, session.getCampaignId());
        rs.completeSpawn(List.of(bossEntityId));
        rs.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);
        assertTrue(rs.onEnemyDied(rs.getRoomInstanceId(), bossEntityId));
        assertEquals(RoomSession.RoomTickOutcome.BOSS_CLEARED_OPEN_STORY, rs.finishCombatTick(true, session));
        return rs;
    }
}
