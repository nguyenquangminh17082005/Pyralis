package io.github.pyralis.progression;

import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.progression.RoomHazardLifecycle.HazardDamageHit;
import io.github.pyralis.progression.RoomHazardLifecycle.HazardEvent;
import io.github.pyralis.progression.RoomHazardLifecycle.HazardEventType;
import io.github.pyralis.progression.RoomHazardLifecycle.HazardPhase;
import io.github.pyralis.progression.RoomHazardLifecycle.HazardSnapshot;
import io.github.pyralis.progression.RoomHazardLifecycle.TargetHitbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartDPhase5Hazard4x4Test {

    @Test
    void d5_1_fourByFourGeometryAndSafeSpawnValidation() {
        // Tat ca preset 12 phong deu hop le: kich thuoc 4x4 (128x128px), cach xa player-start & portal
        for (int ch = 1; ch <= 3; ch++) {
            for (int r = 1; r <= 4; r++) {
                List<HazardZone4x4> preset = RoomHazardPresets.forRoom("c" + ch + "_r" + r);
                for (HazardZone4x4 z : preset) {
                    assertEquals(4, z.widthTiles());
                    assertEquals(4, z.heightTiles());
                    assertEquals(128f, z.worldWidth(), 0.001f);
                    assertEquals(128f, z.worldHeight(), 0.001f);
                }
            }
        }

        // Chan bay 4x4 de len player-start (x=104, y=296 -> tile 3,9)
        HazardZone4x4 onSpawn = HazardZone4x4.standard("bad_spawn", "spike_4x4", 2, 8, 0f, 8);
        assertThrows(IllegalArgumentException.class, () -> HazardZone4x4.validateLayout(
            List.of(onSpawn), 32, 18, 104f, 296f, 904f, 296f, 96f
        ));

        // Chan bay 4x4 de len portal (x=904, y=296 -> tile 28,9)
        HazardZone4x4 onPortal = HazardZone4x4.standard("bad_portal", "spike_4x4", 26, 8, 0f, 8);
        assertThrows(IllegalArgumentException.class, () -> HazardZone4x4.validateLayout(
            List.of(onPortal), 32, 18, 104f, 296f, 904f, 296f, 96f
        ));

        // Chan 2 bay 4x4 chong nhau
        HazardZone4x4 a = HazardZone4x4.standard("t1", "spike_4x4", 12, 7, 0f, 8);
        HazardZone4x4 b = HazardZone4x4.standard("t2", "spike_4x4", 15, 7, 0f, 8);
        assertThrows(IllegalArgumentException.class, () -> HazardZone4x4.validateLayout(
            List.of(a, b), 32, 18, 104f, 296f, 904f, 296f, 96f
        ));
    }

    @Test
    void d5_2_lifecycleGatingFreezeOnPauseDashInvulnerabilityAndDisarmOnClear() {
        ProfileDto profile = new ProfileDto();
        CampaignSession campaign = new CampaignSession(profile);
        campaign.startNewCampaign("fighter", "chapter_1", "c1_r1", "sword_bronze", MetaStats.fullVitals("fighter", profile));

        RoomDefinition def = RoomCatalog.room("c1_r1");
        RoomSession room = new RoomSession(def, campaign.getCampaignId());
        List<Long> enemyIds = new ArrayList<>();
        for (int i = 0; i < def.enemies().size(); i++) enemyIds.add(2000L + i);
        room.completeSpawn(enemyIds);

        HazardZone4x4 trap = new HazardZone4x4(
            "trap_01", "spike_4x4", 14, 7, 32f, 0f, 0.2f, 0.2f, 0.5f, 0.25f, 10, false
        );
        RoomHazardLifecycle hazards = new RoomHazardLifecycle(room, List.of(trap));

        TargetHitbox playerInside = new TargetHitbox(1L, true, true, false, 14 * 32f + 16f, 7 * 32f + 16f, 24f, 24f);
        TargetHitbox playerDashing = new TargetHitbox(1L, true, true, true, 14 * 32f + 16f, 7 * 32f + 16f, 24f, 24f);
        TargetHitbox mobInside = new TargetHitbox(2000L, false, true, false, 14 * 32f + 32f, 7 * 32f + 32f, 24f, 24f);

        // 1. Khi phong chua ACTIVE (dang LOADING countdown) -> dong bang, khong tick, khong gay damage
        assertTrue(hazards.step(0.1f, room, false, List.of(playerInside)).isEmpty());
        assertEquals(HazardPhase.IDLE, hazards.snapshots().get(0).phase());
        assertEquals(0f, hazards.snapshots().get(0).phaseProgress(), 0.0001f);

        // Chuyen sang ACTIVE
        room.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);
        assertEquals(RoomState.ACTIVE, room.getState());

        // 2. Khi Pause -> dong bang hoan toan
        assertTrue(hazards.step(0.1f, room, true, List.of(playerInside)).isEmpty());
        assertEquals(0f, hazards.snapshots().get(0).phaseProgress(), 0.0001f);

        // 3. Qua IDLE (0.2s) -> TELEGRAPH (0.2s) -> ACTIVE
        assertTrue(hazards.step(0.1f, room, false, List.of(playerInside)).isEmpty());
        assertTrue(hazards.step(0.1f, room, false, List.of(playerInside)).isEmpty());
        assertEquals(HazardPhase.TELEGRAPH, hazards.snapshots().get(0).phase());

        assertTrue(hazards.step(0.1f, room, false, List.of(playerInside)).isEmpty());
        // Tick chuyen sang ACTIVE khi nguoi choi dang dash (invulnerable=true) + co mob dung trong bay
        List<HazardDamageHit> dashHits = hazards.step(0.1f, room, false, List.of(playerDashing, mobInside));
        assertEquals(HazardPhase.ACTIVE, hazards.snapshots().get(0).phase());
        assertTrue(dashHits.isEmpty(), "Dang dash invulnerable khong bi sat thuong va mob khong bi bay gay hai");

        // 4. Het i-frame -> trung 1 hit dung bang damagePerTick (10), tick ngay sau chua het hitInterval khong trung lap
        List<HazardDamageHit> firstHit = hazards.step(0.05f, room, false, List.of(playerInside));
        assertEquals(1, firstHit.size());
        assertEquals(10, firstHit.get(0).damage());
        assertEquals(1L, firstHit.get(0).targetEntityId());

        List<HazardDamageHit> cooldownHit = hazards.step(0.05f, room, false, List.of(playerInside));
        assertTrue(cooldownHit.isEmpty(), "Khong gay sat thuong lap khi chua het hitIntervalSeconds");

        // 5. Clear phong -> PORTAL_READY -> bay lap tuc DISARMED de nguoi choi di shop/cong an toan
        for (Long id : enemyIds) {
            assertTrue(room.onEnemyDied(room.getRoomInstanceId(), id));
        }
        assertEquals(RoomSession.RoomTickOutcome.NORMAL_CLEARED_OPEN_PORTAL, room.finishCombatTick(true, campaign));
        assertEquals(RoomState.PORTAL_READY, room.getState());

        assertTrue(hazards.step(0.1f, room, false, List.of(playerInside)).isEmpty());
        assertTrue(hazards.isDisarmed());
        HazardSnapshot snapAfterClear = hazards.snapshots().get(0);
        assertEquals(HazardPhase.DISARMED, snapAfterClear.phase());

        List<HazardEvent> events = hazards.drainEvents();
        assertTrue(events.stream().anyMatch(e -> e.type() == HazardEventType.TELEGRAPH_STARTED));
        assertTrue(events.stream().anyMatch(e -> e.type() == HazardEventType.ACTIVATED));
        assertTrue(events.stream().anyMatch(e -> e.type() == HazardEventType.DAMAGE_APPLIED));
        assertTrue(events.stream().anyMatch(e -> e.type() == HazardEventType.DISARMED));
    }

    @Test
    void d5_3_lethalHazardCausesDefeatRollbackAndDisposeEmitsNoGhostHits(@TempDir Path tempDir) {
        SaveRepository repo = new SaveRepository(tempDir);
        ProfileDto profile = new ProfileDto();
        CampaignSession campaign = new CampaignSession(profile);
        CheckpointDto cp = campaign.startNewCampaign(
            "fighter", "chapter_1", "c1_r1", "sword_bronze", MetaStats.fullVitals("fighter", profile)
        );
        assertTrue(repo.saveCheckpoint(campaign.getProfileSnapshot(), cp).success());

        RoomDefinition def = RoomCatalog.room("c1_r1");
        RoomSession room = new RoomSession(def, campaign.getCampaignId());
        List<Long> enemyIds = new ArrayList<>();
        for (int i = 0; i < def.enemies().size(); i++) enemyIds.add(3000L + i);
        room.completeSpawn(enemyIds);
        room.updateLoadingCountdown(RoomSession.ENTRY_COUNTDOWN_SECONDS);

        HazardZone4x4 lethalTrap = new HazardZone4x4(
            "trap_lethal", "ember_4x4", 14, 7, 32f, 0f, 0.1f, 0.1f, 1.0f, 0.2f, 15, false
        );
        RoomHazardLifecycle hazards = new RoomHazardLifecycle(room, List.of(lethalTrap));
        TargetHitbox lowHpPlayer = new TargetHitbox(1L, true, true, false, 14 * 32f + 10f, 7 * 32f + 10f, 20f, 20f);

        hazards.step(0.1f, room, false, List.of(lowHpPlayer)); // IDLE -> TELEGRAPH
        List<HazardDamageHit> lethalHits = hazards.step(0.1f, room, false, List.of(lowHpPlayer)); // TELEGRAPH -> ACTIVE + hit
        assertEquals(1, lethalHits.size());

        // Gia lap nguoi choi mat het HP do bay -> finishCombatTick(false) phai tra PLAYER_FAILED
        int playerHp = 10 - lethalHits.get(0).damage();
        assertTrue(playerHp <= 0);
        RoomSession.RoomTickOutcome outcome = room.finishCombatTick(false, campaign);
        assertEquals(RoomSession.RoomTickOutcome.PLAYER_FAILED, outcome);
        assertEquals(RoomState.FAILED, room.getState());

        // Tick tiep theo tu dong vo hieu hoa bay; dispose xoa sach khong phat hit ma
        assertTrue(hazards.step(0.1f, room, false, List.of(lowHpPlayer)).isEmpty());
        assertTrue(hazards.isDisarmed());

        room.dispose();
        hazards.dispose();
        assertTrue(hazards.isDisposed());
        assertTrue(hazards.step(0.1f, room, false, List.of(lowHpPlayer)).isEmpty());
        assertTrue(hazards.drainEvents().isEmpty());

        // Retry chapter -> rollback sach ve checkpoint, save.json khong chua du lieu bay, phong moi reset ve IDLE
        campaign.retryChapter();
        assertEquals(0, campaign.getGold());
        assertEquals(0, campaign.getSoulsEarnedInChapter());
        assertEquals(SaveRepository.LoadStatus.LOADED_MAIN, repo.load().status());

        RoomSession retryRoom = new RoomSession(def, campaign.getCampaignId());
        RoomHazardLifecycle retryHazards = new RoomHazardLifecycle(retryRoom, List.of(lethalTrap));
        assertEquals(HazardPhase.IDLE, retryHazards.snapshots().get(0).phase());
        assertFalse(retryHazards.isDisarmed());
        assertFalse(retryHazards.isDisposed());
    }
}
