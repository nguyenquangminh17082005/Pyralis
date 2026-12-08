package io.github.pyralis.progression;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.model.Mage;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.world.CollisionNavigationAdapter;
import io.github.pyralis.world.GridCollisionWorld;
import io.github.pyralis.world.WorldPoint;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class E1CampaignIntegrationTest {
    @TempDir Path directory;

    @Test
    void newAndContinuePreserveProfileClassEquipmentAndIndependentCheckpoint() {
        ProfileDto profile = new ProfileDto();
        profile.unlockedStoryIds.add("memory_01");
        CampaignSession campaign = new CampaignSession(profile);
        var checkpoint = campaign.startNewCampaign("mage", "chapter_1", "c1_r1",
                "staff_bronze", new VitalsDto(85, 100, 80));
        SaveRepository repository = new SaveRepository(directory);
        assertTrue(repository.saveCheckpoint(campaign.getProfileSnapshot(), checkpoint).success());

        campaign.equipPurchasedArmor("armor_gold", 12, 7);
        campaign.tryConsumePotion(true);
        var loaded = repository.load().data();
        CampaignSession continued = new CampaignSession(loaded.profile);
        continued.restoreFromCheckpoint(loaded.checkpoint);
        var player = PlayableCharacterFactory.create(continued, new WorldPoint(2.5f, 3.5f));

        assertInstanceOf(Mage.class, player);
        assertEquals("armor_bronze", continued.getArmorId());
        assertEquals("staff_bronze", continued.getWeaponId());
        assertEquals(2, continued.getHpPotions());
        assertEquals(2, continued.getManaPotions());
        assertEquals(8, continued.getShopStock().size());
        assertFalse(continued.getShopStock().containsKey("sword_silver"));
        assertEquals(8, player.getEffectiveStats().getTotalArmor());
        assertEquals(17, player.getEffectiveStats().getTotalMagicResist());
        assertEquals(100, player.getVitals().getMana());
        assertTrue(continued.getProfileSnapshot().unlockedStoryIds.contains("memory_01"));
    }

    @Test
    void failedSaveDoesNotReportSuccessOrWriteOverAnUnrelatedFile() throws Exception {
        Path file = directory.resolve("not-a-directory");
        Files.writeString(file, "preserve");
        SaveRepository repository = new SaveRepository(file);
        assertFalse(repository.saveCheckpoint(new ProfileDto(), null).success());
        assertEquals("preserve", Files.readString(file));
    }

    @Test
    void sharedEnemyModelEmitsOneDeathAndUsesSamePositionAsAi() {
        var enemy = EntityFactory.createEnemy("ash_soldier", 1, 2f, 3f);
        AtomicInteger deaths = new AtomicInteger();
        enemy.setDeathListener(entity -> deaths.incrementAndGet());
        enemy.setWorldPosition(4f, 5f);
        assertEquals(4f, enemy.getPosition().getX());
        enemy.getWorldPosition().set(100f, 100f);
        assertEquals(4f, enemy.getPosition().getX());
        enemy.receiveDamage(new DamageResult(1000));
        enemy.receiveDamage(new DamageResult(1000));
        assertEquals(1, deaths.get());
        assertEquals(0, enemy.getVitals().getHp());
    }

    @Test
    void aiNavigationAndRaycastReadAuthoritativeCollision() {
        boolean[][] walls = new boolean[8][8];
        walls[3][2] = true;
        var collision = new GridCollisionWorld(8, 8, walls);
        var navigation = new CollisionNavigationAdapter(collision, 8, 8);
        assertTrue(navigation.isTileBlocked(3, 2));
        assertFalse(navigation.canFitAt(3.5f, 2.5f, 0.6f));
        assertFalse(navigation.hasLineOfSight(new Vector2(1.5f, 2.5f), new Vector2(6f, 2.5f), 0.1f));
        assertTrue(navigation.hasLineOfSight(new Vector2(1.5f, 4.5f), new Vector2(6f, 4.5f), 0.1f));
    }
}
