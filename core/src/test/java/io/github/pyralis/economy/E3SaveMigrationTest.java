package io.github.pyralis.economy;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.CampaignSession;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class E3SaveMigrationTest {
    @TempDir Path directory;
    private String serialize(SaveFileDto save) {
        Json json = new Json(); json.setOutputType(JsonWriter.OutputType.json); json.setUsePrototypes(false);
        return json.toJson(save);
    }
    private SaveFileDto fixture() {
        var profile = new ProfileDto(); profile.soulBalance = 20; profile.unlockedStoryIds.add("memory_01");
        var campaign = new CampaignSession(profile);
        campaign.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", new VitalsDto(85, 100, 80));
        return new SaveFileDto(profile, campaign.getCheckpointSnapshot());
    }
    @Test void schema1MigratesInMemoryAndPreservesOriginalUntilSuccessfulWrite() throws Exception {
        var old = fixture(); old.schemaVersion = 1; old.checkpoint.armorId = null;
        old.checkpoint.armorPhysicalBonus = 0; old.checkpoint.armorMagicBonus = 0;
        old.checkpoint.shopStock.remove("staff_diamond"); old.checkpoint.gold = 42;
        String original = serialize(old); Path file = directory.resolve("save.json"); Files.writeString(file, original);
        var repository = new SaveRepository(directory); var loaded = repository.load();
        assertNotNull(loaded.data()); assertEquals(3, loaded.data().schemaVersion); assertEquals(0, loaded.data().profile.soulBalance);
        assertTrue(loaded.data().profile.seenStoriesByClass.fighter.isEmpty());
        assertTrue(loaded.data().profile.seenStoriesByClass.mage.isEmpty());
        assertEquals("armor_bronze", loaded.data().checkpoint.armorId); assertEquals(42, loaded.data().checkpoint.gold);
        assertEquals(8, loaded.data().checkpoint.shopStock.size()); assertEquals(original, Files.readString(file));
        assertTrue(repository.saveCheckpoint(loaded.data().profile, loaded.data().checkpoint).success());
        assertEquals(original, Files.readString(directory.resolve("save.json.bak")));
        assertEquals(3, repository.load().data().schemaVersion);
    }
    @Test void unknownEquipmentRejectsContinueWithoutChangingFiles() throws Exception {
        var save = fixture(); save.schemaVersion = 1; save.checkpoint.weaponId = "unrecognized_staff";
        String original = serialize(save); Files.writeString(directory.resolve("save.json"), original);
        assertNull(new SaveRepository(directory).load().data()); assertEquals(original, Files.readString(directory.resolve("save.json")));
    }
    @Test void corruptMainRecoversBackupAndMissingMainAlsoRecoversBackup() throws Exception {
        var repository = new SaveRepository(directory); var save = fixture();
        assertTrue(repository.saveCheckpoint(save.profile, save.checkpoint).success());
        save.profile.soulBalance = 10; assertTrue(repository.saveCheckpoint(save.profile, save.checkpoint).success());
        Files.writeString(directory.resolve("save.json"), "broken");
        assertEquals(SaveRepository.LoadStatus.RECOVERED_FROM_BACKUP, repository.load().status());
        assertEquals(20, repository.load().data().profile.soulBalance);
        Files.delete(directory.resolve("save.json"));
        assertEquals(SaveRepository.LoadStatus.RECOVERED_FROM_BACKUP, repository.load().status());
    }
    @Test void invalidRanksNegativeWalletAndCrossClassGearAreRejected() {
        var repository = new SaveRepository(directory); var save = fixture();
        save.profile.soulBalance = -1; assertFalse(repository.saveCheckpoint(save.profile, save.checkpoint).success());
        save.profile.soulBalance = 20; save.profile.upgrades.get("mage").mana = 4;
        assertFalse(repository.saveCheckpoint(save.profile, save.checkpoint).success());
        save.profile.upgrades.get("mage").mana = 0; save.checkpoint.weaponId = "sword_bronze";
        assertFalse(repository.saveCheckpoint(save.profile, save.checkpoint).success());
    }
    @Test void cannotSaveProfileOverUnreadableCheckpoint() throws Exception {
        Files.writeString(directory.resolve("save.json"), "broken");
        assertFalse(new SaveRepository(directory).saveProfileOnly(new ProfileDto()).success());
        assertEquals("broken", Files.readString(directory.resolve("save.json")));
    }
    @Test void futureVersionNeverFallsBackToOlderBackup() throws Exception {
        var save = fixture(); Files.writeString(directory.resolve("save.json.bak"), serialize(save));
        save.schemaVersion = 99; String original = serialize(save); Files.writeString(directory.resolve("save.json"), original);
        var repository = new SaveRepository(directory); assertNull(repository.load().data());
        assertFalse(new UpgradeService(repository, () -> true).purchase("mage", EconomyCatalog.Track.HP, 0).success());
        assertEquals(original, Files.readString(directory.resolve("save.json")));
    }
}
