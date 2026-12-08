package io.github.pyralis.economy;

import static org.junit.jupiter.api.Assertions.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.*;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.world.WorldPoint;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class E3EconomyTest {
    @TempDir Path directory;
    private SaveRepository repository() { return new SaveRepository(directory); }
    private CampaignSession campaign(String character, int soulBalance) {
        ProfileDto profile = new ProfileDto(); profile.soulBalance = soulBalance;
        CampaignSession campaign = new CampaignSession(profile);
        campaign.startNewCampaign(character, "chapter_1", "c1_r1", character.equals("mage") ? "staff_bronze" : "sword_bronze",
                MetaStats.fullVitals(character, profile));
        assertTrue(repository().saveCheckpoint(profile, campaign.getCheckpointSnapshot()).success());
        return campaign;
    }
    private RoomSession active(CampaignSession campaign) {
        RoomSession room = new RoomSession(RoomCatalog.room(campaign.getCurrentRoomId()));
        room.completeSpawn(java.util.stream.LongStream.rangeClosed(10, 9 + room.getDefinition().enemies().size()).boxed().toList());
        room.updateLoadingCountdown(1); return room;
    }
    private RoomSession clear(CampaignSession campaign) {
        var room = active(campaign);
        for (long id = 10; id < 10 + room.getDefinition().enemies().size(); id++) assertTrue(room.onEnemyDied(room.getRoomInstanceId(), id));
        room.finishCombatTick(true, campaign); return room;
    }
    private TransitionContext context(CampaignSession campaign, RoomSession room, boolean shop) {
        var def = room.getDefinition();
        return new TransitionContext(campaign.getCampaignId(), def.id(), def.chapterId(), def.nextRoomId(),
                def.nextChapterId() == null ? def.chapterId() : def.nextChapterId(), shop);
    }
    private void next(CampaignSession campaign, RoomSession room) {
        assertTrue(new CampaignTransactions(repository()).advance(campaign, room, context(campaign, room, false)).success());
    }
    private RoomSession unlockedShopRoom(CampaignSession campaign) { next(campaign, clear(campaign)); return clear(campaign); }

    @Test void catalogHasEightClassItemsAndBronzeIsNeverSold() {
        var catalog = EconomyData.catalog();
        for (String character : List.of("fighter", "mage")) {
            var items = catalog.shopItems(character);
            assertEquals(8, items.size()); assertEquals(8, items.stream().map(EconomyCatalog.Item::id).distinct().count());
            assertTrue(items.stream().noneMatch(item -> item.tier() == 1));
            assertTrue(items.stream().allMatch(item -> item.character().equals("any") || item.character().equals(character)));
            assertEquals("hp_potion", items.get(3).id()); assertEquals("mana_potion", items.get(7).id());
        }
    }
    @Test void deathsPayAfterValidTickOnceAndOnlyGoldAndSouls() {
        var campaign = campaign("fighter", 0); var room = active(campaign);
        assertFalse(room.onEnemyDied("stale", 10)); assertFalse(room.onEnemyDied(room.getRoomInstanceId(), 999));
        assertTrue(room.onEnemyDied(room.getRoomInstanceId(), 10)); assertFalse(room.onEnemyDied(room.getRoomInstanceId(), 10));
        assertEquals(0, campaign.getGold()); room.finishCombatTick(true, campaign);
        assertEquals(8, campaign.getGold()); assertEquals(1, campaign.getSoulsEarnedInChapter());
        assertEquals(1, room.drainRewardEvents().size()); room.finishCombatTick(true, campaign);
        assertTrue(room.drainRewardEvents().isEmpty()); assertEquals(8, campaign.getGold());
        for (long id = 11; id < 10 + room.getDefinition().enemies().size(); id++) room.onEnemyDied(room.getRoomInstanceId(), id);
        room.finishCombatTick(true, campaign); assertEquals(66, campaign.getGold()); assertEquals(7, campaign.getSoulsEarnedInChapter());
        assertEquals(RoomState.PORTAL_READY, room.getState());
        assertEquals("sword_bronze", campaign.getWeaponId()); assertEquals(2, campaign.getHpPotions());
    }
    @Test void simultaneousBossAndPlayerDeathPaysNothingAndUnlocksNothing() {
        var campaign = campaign("mage", 0);
        for (int index = 0; index < 3; index++) next(campaign, clear(campaign));
        var room = active(campaign); int gold = campaign.getGold(), souls = campaign.getSoulsEarnedInChapter();
        room.onEnemyDied(room.getRoomInstanceId(), 10); room.finishCombatTick(false, campaign);
        assertEquals(RoomState.FAILED, room.getState()); assertEquals(gold, campaign.getGold());
        assertEquals(souls, campaign.getSoulsEarnedInChapter()); assertFalse(campaign.getProfileSnapshot().unlockedStoryIds.contains("memory_01"));
        assertTrue(room.drainRewardEvents().isEmpty());
    }
    @Test void chapterOnePays286Gold32SoulsWithoutItemsAndStoryDoesNotBank() {
        var campaign = campaign("fighter", 0);
        for (int index = 0; index < 3; index++) next(campaign, clear(campaign));
        var boss = clear(campaign);
        assertEquals(286, campaign.getGold()); assertEquals(32, campaign.getSoulsEarnedInChapter());
        assertEquals("sword_bronze", campaign.getWeaponId()); assertEquals("armor_bronze", campaign.getArmorId());
        assertEquals(2, campaign.getHpPotions()); assertEquals(2, campaign.getManaPotions());
        assertTrue(new CampaignTransactions(repository()).saveStory(campaign).success());
        assertEquals(0, repository().load().data().profile.soulBalance);
        assertTrue(repository().load().data().profile.unlockedStoryIds.contains("memory_01"));
        boss.onStoryFinished(campaign); next(campaign, boss);
        assertEquals(32, repository().load().data().profile.soulBalance); assertEquals(0, campaign.getSoulsEarnedInChapter());
        assertEquals("chapter_2", campaign.getCurrentChapterId()); assertFalse(campaign.isShopUnlocked());
        assertEquals(286, campaign.getGold()); assertEquals(32, campaign.getProfileSnapshot().soulBalance);
        assertFalse(new CampaignTransactions(repository()).advance(campaign, boss, context(campaign, boss, false)).success());
    }
    @Test void shopRejectsLockedWrongClassAndSameOrLowerTiersAndRepeatedQuote() {
        var campaign = campaign("fighter", 0); var first = clear(campaign);
        var locked = new ShopService(campaign, first, context(campaign, first, true)); assertFalse(locked.open());
        assertFalse(locked.purchase("sword_silver", 0).success()); next(campaign, first);
        var second = clear(campaign); campaign.creditReward("fixture", 1000, 0);
        var shop = new ShopService(campaign, second, context(campaign, second, true)); assertTrue(shop.open());
        assertFalse(shop.purchase("staff_silver", shop.revision()).success()); assertFalse(shop.purchase("sword_bronze", shop.revision()).success());
        long revision = shop.revision(); int gold = campaign.getGold();
        assertTrue(shop.purchase("sword_diamond", revision).success()); assertEquals(gold - 520, campaign.getGold());
        assertFalse(shop.purchase("sword_diamond", revision).success()); assertFalse(shop.purchase("sword_gold", shop.revision()).success());
        assertEquals(18, campaign.getWeaponAttackBonus());
        var player = PlayableCharacterFactory.create(campaign, new WorldPoint(3, 3)); assertEquals(34, player.getEffectiveStats().getTotalAttackPower());
        shop.close(); assertFalse(shop.purchase("armor_silver", shop.revision()).success());
    }
    @Test void potionsRespectCapStockAndCloseReopenDoesNotResetStock() {
        var campaign = campaign("mage", 0); var room = unlockedShopRoom(campaign); campaign.creditReward("fixture", 100, 0);
        var shop = new ShopService(campaign, room, context(campaign, room, true)); assertTrue(shop.open());
        long quote = shop.revision(); assertTrue(shop.purchase("hp_potion", quote).success());
        assertFalse(shop.purchase("hp_potion", quote).success()); assertEquals(3, campaign.getHpPotions());
        assertFalse(shop.purchase("hp_potion", shop.revision()).success()); assertEquals(3, campaign.getShopStock().get("hp_potion"));
        shop.close(); assertTrue(shop.open()); assertEquals(3, campaign.getShopStock().get("hp_potion"));
        campaign.retryChapter(); assertFalse(shop.purchase("armor_silver", shop.revision()).success());
        assertEquals(4, campaign.getShopStock().get("hp_potion")); assertEquals(2, campaign.getHpPotions());
        assertEquals(0, campaign.getGold()); assertEquals(0, campaign.getSoulsEarnedInChapter());
    }
    @Test void postBossShopBelongsToSourceAndPurchasesEnterNextCheckpoint() {
        var campaign = campaign("fighter", 0);
        for (int i = 0; i < 3; i++) next(campaign, clear(campaign)); var boss = clear(campaign); boss.onStoryFinished(campaign);
        var context = context(campaign, boss, true); var shop = new ShopService(campaign, boss, context); assertTrue(shop.open());
        assertTrue(shop.purchase("sword_silver", shop.revision()).success());
        assertEquals("chapter_1", campaign.getCurrentChapterId()); assertEquals(32, campaign.getSoulsEarnedInChapter());
        assertTrue(new CampaignTransactions(repository()).advance(campaign, boss, context).success());
        assertEquals("sword_silver", repository().load().data().checkpoint.weaponId);
        assertEquals(106, repository().load().data().checkpoint.gold); assertEquals(1, campaign.getShopStock().get("sword_silver"));
        campaign.creditReward("temporary", 8, 1); campaign.retryChapter();
        assertEquals("sword_silver", campaign.getWeaponId()); assertEquals(106, campaign.getGold()); assertEquals(32, campaign.getProfileSnapshot().soulBalance);
    }
    @Test void upgrade20Minus10ThenEarn5AndDieKeeps10AndUpgrade() {
        var campaign = campaign("fighter", 20);
        assertTrue(new UpgradeService(repository(), () -> true).purchase("fighter", EconomyCatalog.Track.HP, 0).success());
        var save = repository().load().data(); assertEquals(10, save.profile.soulBalance); assertEquals(125, save.checkpoint.startVitals.hp);
        assertEquals(0, save.profile.upgrades.get("mage").hp);
        campaign = new CampaignSession(save.profile); campaign.restoreFromCheckpoint(save.checkpoint);
        campaign.creditReward("five", 40, 5); campaign.retryChapter();
        assertEquals(10, campaign.getProfileSnapshot().soulBalance); assertEquals(0, campaign.getSoulsEarnedInChapter());
        assertEquals(125, PlayableCharacterFactory.create(campaign, new WorldPoint(3, 3)).getVitals().getHp());
        assertEquals(1, campaign.getProfileSnapshot().upgrades.get("fighter").hp);
    }
    @Test void upgradesPreserveOtherClassCheckpointAndRanksCapAndRejectDuplicate() {
        campaign("mage", 200); var service = new UpgradeService(repository(), () -> true);
        assertTrue(service.purchase("fighter", EconomyCatalog.Track.POWER, 0).success());
        assertFalse(service.purchase("fighter", EconomyCatalog.Track.POWER, 0).success());
        assertTrue(service.purchase("fighter", EconomyCatalog.Track.POWER, 1).success());
        assertTrue(service.purchase("fighter", EconomyCatalog.Track.POWER, 2).success());
        assertFalse(service.purchase("fighter", EconomyCatalog.Track.POWER, 3).success());
        var save = repository().load().data(); assertEquals(140, save.profile.soulBalance); assertEquals("mage", save.checkpoint.characterId);
        assertEquals(85, save.checkpoint.startVitals.hp); assertEquals(19, MetaStats.stats("fighter", save.profile).getBaseAttack());
        assertEquals(12, MetaStats.stats("mage", save.profile).getBaseAttack());
    }
    @Test void skillBonusIsLinearAndAppliedOnlyOnce() {
        var campaign = campaign("mage", 200); var service = new UpgradeService(repository(), () -> true);
        for (int rank = 0; rank < 3; rank++) assertTrue(service.purchase("mage", EconomyCatalog.Track.SKILL_DAMAGE, rank).success());
        var save = repository().load().data(); campaign = new CampaignSession(save.profile); campaign.restoreFromCheckpoint(save.checkpoint);
        var player = PlayableCharacterFactory.create(campaign, new WorldPoint(3, 3));
        assertEquals(2.6f, new io.github.pyralis.combat.ProjectileSkill(player).damageCoefficient(), .0001f);
        assertEquals(12, player.getBaseStats().getBaseAttack()); assertEquals(80, save.profile.soulBalance);
    }
    @Test void failedUpgradeWriteLeavesFeeRankAndCheckpointUntouched() {
        campaign("fighter", 20);
        SaveRepository failing = new SaveRepository(directory) {
            @Override public synchronized SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto cp) { return new SaveResult(false, "FIXTURE_IO", "write failed"); }
        };
        assertFalse(new UpgradeService(failing, () -> true).purchase("fighter", EconomyCatalog.Track.HP, 0).success());
        var saved = repository().load().data(); assertEquals(20, saved.profile.soulBalance); assertEquals(0, saved.profile.upgrades.get("fighter").hp); assertEquals(120, saved.checkpoint.startVitals.hp);
    }
    @Test void failedChapterBankKeepsSourcePendingAndCanRetryOnce() {
        var campaign = campaign("fighter", 0);
        for (int i = 0; i < 3; i++) next(campaign, clear(campaign)); var boss = clear(campaign); boss.onStoryFinished(campaign);
        SaveRepository failing = new SaveRepository(directory) {
            @Override public synchronized SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto cp) { return new SaveResult(false, "FIXTURE_IO", "write failed"); }
        };
        var context = context(campaign, boss, false);
        assertFalse(new CampaignTransactions(failing).advance(campaign, boss, context).success());
        assertEquals("chapter_1", campaign.getCurrentChapterId()); assertEquals(32, campaign.getSoulsEarnedInChapter()); assertEquals(RoomState.PORTAL_READY, boss.getState());
        assertEquals(0, repository().load().data().profile.soulBalance);
        assertTrue(new CampaignTransactions(repository()).advance(campaign, boss, context).success()); assertEquals(32, campaign.getProfileSnapshot().soulBalance);
    }
    @Test void victoryBanksOnlyOnceAndClearsContinueCheckpoint() {
        var campaign = campaign("mage", 0); var transactions = new CampaignTransactions(repository()); RoomSession finalBoss = null;
        for (int chapter = 0; chapter < 3; chapter++) {
            for (int i = 0; i < 3; i++) next(campaign, clear(campaign));
            finalBoss = clear(campaign);
            if (chapter < 2) { finalBoss.onStoryFinished(campaign); next(campaign, finalBoss); }
        }
        assertTrue(transactions.finishVictory(campaign, finalBoss).success()); assertFalse(transactions.finishVictory(campaign, finalBoss).success());
        var save = repository().load().data(); assertEquals(100, save.profile.soulBalance); assertTrue(save.profile.completedGame); assertNull(save.checkpoint);
        assertEquals(0, campaign.getSoulsEarnedInChapter()); assertEquals(RoomState.VICTORY, finalBoss.getState());
    }

    @Test void upgradeServiceRejectsInGameContextAndInsufficientSavedSouls() {
        var campaign = campaign("fighter", 0); campaign.creditReward("pending", 0, 50);
        assertFalse(new UpgradeService(repository(), () -> false).purchase("fighter", EconomyCatalog.Track.HP, 0).success());
        assertFalse(new UpgradeService(repository(), () -> true).purchase("fighter", EconomyCatalog.Track.HP, 0).success());
        assertEquals(0, repository().load().data().profile.soulBalance);
    }

    @Test void quittingAndNewGameKeepProfileButDiscardTemporaryChapterResources() {
        var campaign = campaign("fighter", 20); clear(campaign);
        var loaded = repository().load().data(); var continued = new CampaignSession(loaded.profile);
        continued.restoreFromCheckpoint(loaded.checkpoint);
        assertEquals(0, continued.getGold()); assertEquals(0, continued.getSoulsEarnedInChapter());
        var newCheckpoint = continued.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", MetaStats.fullVitals("mage", loaded.profile));
        assertEquals(20, continued.getProfileSnapshot().soulBalance); assertEquals(0, newCheckpoint.gold);
        assertEquals("staff_bronze", newCheckpoint.weaponId); assertEquals(2, newCheckpoint.manaPotions);
    }

    @Test void staleStorySessionCannotRefundAMenuUpgrade() {
        var oldSession = campaign("fighter", 20);
        assertTrue(new UpgradeService(repository(), () -> true).purchase("fighter", EconomyCatalog.Track.HP, 0).success());
        oldSession.unlockStory("memory_01");
        assertTrue(new CampaignTransactions(repository()).saveStory(oldSession).success());
        var saved = repository().load().data(); assertEquals(10, saved.profile.soulBalance);
        assertEquals(1, saved.profile.upgrades.get("fighter").hp); assertEquals(125, saved.checkpoint.startVitals.hp);
    }

    @Test void failedVictorySaveLeavesStoryAndPendingForRetry() {
        var campaign = campaign("mage", 0); RoomSession boss = null;
        for (int chapter = 0; chapter < 3; chapter++) {
            for (int i = 0; i < 3; i++) next(campaign, clear(campaign));
            boss = clear(campaign); if (chapter < 2) { boss.onStoryFinished(campaign); next(campaign, boss); }
        }
        SaveRepository failing = new SaveRepository(directory) {
            @Override public synchronized SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto cp) { return new SaveResult(false, "FIXTURE_IO", "write failed"); }
        };
        assertFalse(new CampaignTransactions(failing).finishVictory(campaign, boss).success());
        assertEquals(RoomState.STORY, boss.getState()); assertEquals(35, campaign.getSoulsEarnedInChapter());
        assertFalse(campaign.getProfileSnapshot().completedGame); assertNotNull(repository().load().data().checkpoint);
        assertTrue(new CampaignTransactions(repository()).finishVictory(campaign, boss).success());
        assertEquals(100, repository().load().data().profile.soulBalance);
    }
}
