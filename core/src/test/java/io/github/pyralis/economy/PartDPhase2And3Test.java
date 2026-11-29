package io.github.pyralis.economy;

import io.github.pyralis.economy.EconomyCatalog.Track;
import io.github.pyralis.model.Stats;
import io.github.pyralis.persistence.ProfileSandboxFactory;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.progression.RoomSession;
import io.github.pyralis.progression.RoomSession.RoomTickOutcome;
import io.github.pyralis.progression.RoomState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartDPhase2And3Test {

    @Test
    void d2_1_bossSimultaneousDeathPrefersDefeatAndDisposeEmitsNoRewards() {
        ProfileDto profile = new ProfileDto();
        CampaignSession campaign = new CampaignSession(profile);
        campaign.startNewCampaign("fighter", "chapter_1", "c1_r4", "sword_bronze", MetaStats.fullVitals("fighter", profile));

        RoomDefinition bossDef = RoomCatalog.room("c1_r4");
        RoomSession room = new RoomSession(bossDef, campaign.getCampaignId());
        room.completeSpawn(List.of(9001L));
        room.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);
        assertEquals(RoomState.ACTIVE, room.getState());

        // Boss va nguoi choi cung chet trong 1 tick -> uu tien PLAYER_FAILED, khong thuong/mo truyen
        assertTrue(room.onEnemyDied(room.getRoomInstanceId(), 9001L));
        RoomTickOutcome outcome = room.finishCombatTick(false, campaign);
        assertEquals(RoomTickOutcome.PLAYER_FAILED, outcome);
        assertEquals(RoomState.FAILED, room.getState());
        assertEquals(0, campaign.getGold());
        assertEquals(0, campaign.getSoulsEarnedInChapter());
        assertTrue(campaign.getProfileSnapshot().unlockedStoryIds.isEmpty());

        // Dispose giua tran khong phat kill hay reward
        room.dispose();
        assertEquals(RoomState.DISPOSED, room.getState());
        assertFalse(room.onEnemyDied(room.getRoomInstanceId(), 9001L));
        assertTrue(room.drainRewardEvents().isEmpty());
    }

    @Test
    void d3_1_shopKeepsEightClassItemsAndExpectedMilestones() {
        EconomyCatalog catalog = EconomyData.catalog();
        assertEquals(8, catalog.shopItems("fighter").size());
        assertEquals(8, catalog.shopItems("mage").size());
        assertEquals(3, catalog.potionLimit());

        List<ShopBalanceReport.GearBenefitRow> fighterRows = ShopBalanceReport.buildGearBenefitTable("fighter");
        assertEquals(6, fighterRows.size(), "6 trang bi Bac/Vang/Kim cuong (khong ban Dong, tru 2 binh)");
        assertEquals("C1_R3", fighterRows.stream().filter(r -> r.itemId().equals("sword_silver")).findFirst().orElseThrow().earliestAffordableMilestone());
        assertEquals("C1_R2", fighterRows.stream().filter(r -> r.itemId().equals("armor_silver")).findFirst().orElseThrow().earliestAffordableMilestone());
        assertEquals("C1_BOSS", fighterRows.stream().filter(r -> r.itemId().equals("armor_gold")).findFirst().orElseThrow().earliestAffordableMilestone());
        assertEquals("C2_R2", fighterRows.stream().filter(r -> r.itemId().equals("sword_gold")).findFirst().orElseThrow().earliestAffordableMilestone());
        assertEquals("C2_BOSS", fighterRows.stream().filter(r -> r.itemId().equals("sword_diamond")).findFirst().orElseThrow().earliestAffordableMilestone());
    }

    @Test
    void d3_2_sandboxProfilesCompareRankZeroVsUpgradedWithIsolatedClassRanks(@TempDir Path tempDir) {
        SaveRepository rank0Repo = ProfileSandboxFactory.createRankZeroSandbox(tempDir.resolve("rank0"), 120);
        SaveRepository upgradedRepo = ProfileSandboxFactory.createUpgradedSandbox(
            tempDir.resolve("upgraded"), 20, "fighter", 2, 2, 1, 1
        );

        ProfileDto p0 = rank0Repo.load().data().profile;
        ProfileDto pUp = upgradedRepo.load().data().profile;

        Stats f0 = MetaStats.stats("fighter", p0);
        Stats fUp = MetaStats.stats("fighter", pUp);
        Stats m0 = MetaStats.stats("mage", p0);
        Stats mUp = MetaStats.stats("mage", pUp);

        assertEquals(f0.getMaxHp() + 10, fUp.getMaxHp());
        assertEquals(f0.getBaseAttack() + 2, fUp.getBaseAttack());
        assertEquals(f0.getMaxMana() + 5, fUp.getMaxMana());
        assertTrue(MetaStats.skillMultiplier("fighter", pUp) > MetaStats.skillMultiplier("fighter", p0));

        // Vi dung chung, rank tach rieng theo class -> mage giu nguyen rank 0
        assertEquals(m0.getMaxHp(), mUp.getMaxHp());
        assertEquals(m0.getBaseAttack(), mUp.getBaseAttack());
        assertEquals(0, pUp.upgrades.get("mage").rank(Track.HP));

        // Chan ghi de thu muc save mac dinh
        assertThrows(IllegalArgumentException.class,
            () -> ProfileSandboxFactory.createRankZeroSandbox(SaveRepository.resolveDefaultSaveDir(), 0));
    }
}
