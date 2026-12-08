package io.github.pyralis.economy;

import io.github.pyralis.economy.EconomyCatalog.Track;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.persistence.SaveRepository.LoadResult;
import io.github.pyralis.persistence.SaveRepository.SaveResult;
import io.github.pyralis.progression.CampaignSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Bang chung kiem thu Phase 1 (D1.1 & D1.2 theo SPEC cai tien 1.1 / RULE-01):
 * - D1.1: Tu choi nang cap khi goi ngoai Menu chinh (pause/shop/truyen/cong/combat).
 * - D1.2: Luu nguyen ven vi Soul + rank; rollback khi ghi file loi; Continue khong hoan Soul da tieu.
 */
class UpgradePhase1RuleTest {

    @Test
    void d1_1_rejectsUpgradeOutsideMainMenuWithoutMutatingWalletOrRank(@TempDir Path tempDir) {
        SaveRepository repo = new SaveRepository(tempDir);
        ProfileDto initialProfile = new ProfileDto();
        initialProfile.soulBalance = 50;
        assertTrue(repo.saveCheckpoint(initialProfile, null).success());

        // Gia lap goi tu ngu canh khong phai Menu chinh (combat / pause / shop / story / portal)
        UpgradeService blockedService = new UpgradeService(repo, () -> false);
        SaveResult result = blockedService.purchase("fighter", Track.HP, 0);

        assertFalse(result.success(), "Phai tu choi nang cap ngoai Menu chinh");
        assertEquals("MENU_ONLY", result.code());

        LoadResult reloaded = repo.load();
        assertNotNull(reloaded.data());
        assertEquals(50, reloaded.data().profile.soulBalance, "Vi Soul phai giu nguyen");
        assertEquals(0, reloaded.data().profile.upgrades.get("fighter").rank(Track.HP), "Rank fighter phai giu nguyen");
        assertEquals(0, reloaded.data().profile.upgrades.get("mage").rank(Track.HP), "Rank mage phai giu nguyen");
    }

    @Test
    void d1_2_savesWalletAndRankAtomicallyAndRollsBackOnWriteFailure(@TempDir Path tempDir) throws Exception {
        SaveRepository repo = new SaveRepository(tempDir);
        ProfileDto initialProfile = new ProfileDto();
        initialProfile.soulBalance = 40;
        assertTrue(repo.saveCheckpoint(initialProfile, null).success());

        UpgradeService menuService = new UpgradeService(repo, () -> true);

        // 1. Gia lap loi ghi file: tao thu muc trung ten save.json.tmp de writeString nem IOException
        Path blockingTempDir = Files.createDirectory(tempDir.resolve("save.json.tmp"));
        SaveResult failed = menuService.purchase("fighter", Track.HP, 0);

        assertFalse(failed.success(), "Loi luu file phai tra ve that bai");
        LoadResult afterFail = repo.load();
        assertEquals(40, afterFail.data().profile.soulBalance, "Loi luu khong duoc tru Soul");
        assertEquals(0, afterFail.data().profile.upgrades.get("fighter").rank(Track.HP), "Loi luu khong duoc tang rank");

        // 2. Go chan va mua lai thanh cong -> luu dong thoi vi va rank
        Files.delete(blockingTempDir);
        int hpRank0Price = EconomyData.catalog().price(Track.HP, 0);
        SaveResult ok = menuService.purchase("fighter", Track.HP, 0);

        assertTrue(ok.success(), "Mua tai Menu chinh phai thanh cong");
        LoadResult afterOk = repo.load();
        assertEquals(40 - hpRank0Price, afterOk.data().profile.soulBalance);
        assertEquals(1, afterOk.data().profile.upgrades.get("fighter").rank(Track.HP));
        assertEquals(0, afterOk.data().profile.upgrades.get("mage").rank(Track.HP));
    }

    @Test
    void d1_2_continueDoesNotRefundSpentSoulsAndKeepsUpgradedRank(@TempDir Path tempDir) {
        SaveRepository repo = new SaveRepository(tempDir);
        ProfileDto profile = new ProfileDto();
        profile.soulBalance = 30;

        // Tao checkpoint dau chapter 1 cho fighter
        CampaignSession started = new CampaignSession(profile);
        VitalsDto initialVitals = MetaStats.fullVitals("fighter", profile);
        CheckpointDto checkpoint = started.startNewCampaign(
            "fighter", "chapter_1", "c1_r1", "sword_bronze", initialVitals
        );
        assertTrue(repo.saveCheckpoint(started.getProfileSnapshot(), checkpoint).success());

        // Thoat ra Menu chinh va mua nang cap HP rank 0 -> 1
        UpgradeService menuService = new UpgradeService(repo, () -> true);
        int price = EconomyData.catalog().price(Track.HP, 0);
        SaveResult bought = menuService.purchase("fighter", Track.HP, 0);
        assertTrue(bought.success());

        // Bam Continue: nap lai profile va checkpoint tu dia
        LoadResult loaded = repo.load();
        assertNotNull(loaded.data());
        assertNotNull(loaded.data().checkpoint);

        CampaignSession resumed = new CampaignSession(loaded.data().profile);
        resumed.restoreFromCheckpoint(loaded.data().checkpoint);

        assertEquals(30 - price, resumed.getProfileSnapshot().soulBalance,
            "Continue khong duoc hoan lai Soul da tieu tai Menu");
        assertEquals(1, resumed.getProfileSnapshot().upgrades.get("fighter").rank(Track.HP),
            "Continue phai giu nguyen rank da nang");
        assertEquals(
            MetaStats.fullVitals("fighter", loaded.data().profile).hp,
            loaded.data().checkpoint.startVitals.hp,
            "startVitals cua checkpoint cung class phai dong bo theo rank moi"
        );
    }
}
