package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.world.GridCollisionWorld;
import io.github.pyralis.world.WorldPoint;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** Phase 4 B4.1 (single-rounding HP) & B4.2 (multi-target AoE, visual cap isolation, projectile pool). */
class Phase4CombatBTest {

    @Test
    void b41EffectiveMaxHpRoundsOnceAndKeepsBossHpUnchanged() {
        // Quai thuong: round(base * chapterFactor * 1.1)
        assertEquals(50, EntityFactory.effectiveMaxHp(EnemyDefinition.ASH_SOLDIER, 1));
        assertEquals(39, EntityFactory.effectiveMaxHp(EnemyDefinition.CINDER_ARCHER, 1));
        assertEquals(44, EntityFactory.effectiveMaxHp(EnemyDefinition.LOST_ACOLYTE, 1));

        assertEquals(62, EntityFactory.effectiveMaxHp(EnemyDefinition.ASH_SOLDIER, 2));
        assertEquals(48, EntityFactory.effectiveMaxHp(EnemyDefinition.CINDER_ARCHER, 2));
        assertEquals(55, EntityFactory.effectiveMaxHp(EnemyDefinition.LOST_ACOLYTE, 2));

        assertEquals(74, EntityFactory.effectiveMaxHp(EnemyDefinition.ASH_SOLDIER, 3));
        assertEquals(58, EntityFactory.effectiveMaxHp(EnemyDefinition.CINDER_ARCHER, 3));
        assertEquals(66, EntityFactory.effectiveMaxHp(EnemyDefinition.LOST_ACOLYTE, 3));

        // Boss giu nguyen HP goc o moi chuong
        assertEquals(450, EntityFactory.createEnemy(2001L, "warden", 1, 5f, 5f).getMaxHp());
        assertEquals(650, EntityFactory.createEnemy(2002L, "priest", 2, 5f, 5f).getMaxHp());
        assertEquals(900, EntityFactory.createEnemy(2003L, "old_king", 3, 5f, 5f).getMaxHp());

        // Khong nhan them lan nao khi tao entity thuc te
        EnemyCombatEntity c3Soldier = EntityFactory.createEnemy(2004L, "ash_soldier", 3, 5f, 5f);
        assertEquals(74, c3Soldier.getMaxHp());
        assertEquals(74, c3Soldier.getHp());
    }

    @Test
    void b42ConeAoeHitsAllNineEnemiesOnceAndReportsTrueEffectiveMaxHp() {
        GridCollisionWorld openWorld = openWorld(20, 20);
        CombatEntity fighter = createPlayer("fighter", new WorldPoint(5f, 5f));

        List<EnemyCombatEntity> enemies = new ArrayList<>();
        // Dat 9 quai trong tam 2.2 tile va goc quat 90 do phia ben phai Fighter
        float[][] offsets = {
                {1.0f, 0.0f}, {1.2f, 0.4f}, {1.2f, -0.4f},
                {1.5f, 0.0f}, {1.6f, 0.5f}, {1.6f, -0.5f},
                {1.9f, 0.0f}, {1.9f, 0.4f}, {1.9f, -0.4f}
        };
        for (int i = 0; i < 9; i++) {
            enemies.add(EntityFactory.createEnemy(3000L + i, "ash_soldier", 3,
                    5f + offsets[i][0], 5f + offsets[i][1]));
        }

        List<CombatHitEvent> hits = new ArrayList<>();
        try (RoomCombatRuntime runtime = new RoomCombatRuntime(
                fighter, enemies, openWorld, "room-b42-aoe", () -> true, () -> 0.99)) {
            runtime.addHitEventListener(hits::add);

            assertEquals(ActionResult.SUCCESS, runtime.requestSkill(new WorldPoint(9f, 5f)));
            runtime.update(1f / 60f, 1f / 60f);

            assertEquals(9, hits.size(), "AoE phai danh trung du ca 9 quai");
            Set<Long> hitTargets = new HashSet<>();
            for (CombatHitEvent hit : hits) {
                assertTrue(hitTargets.add(hit.targetId()), "Moi quai chi trung dung 1 lan");
                assertEquals(74, hit.maxHp(), "CombatHitEvent phai bao dung maxHp moi (74)");
                assertEquals(29, hit.finalDamage()); // round(16 * 1.8) = 29
            }
            for (EnemyCombatEntity enemy : enemies) {
                assertEquals(74 - 29, enemy.getHp());
            }
        }
    }

    @Test
    void b42VisualCapNeverDropsAuthoritativeHitsOrDamage() {
        GridCollisionWorld openWorld = openWorld(20, 20);
        CombatEntity fighter = createPlayer("fighter", new WorldPoint(5f, 5f));

        List<EnemyCombatEntity> enemies = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            enemies.add(EntityFactory.createEnemy(4000L + i, "ash_soldier", 3, 8f + (i % 3), 8f + (i / 3)));
        }

        List<CombatHitEvent> hits = new ArrayList<>();
        try (RoomCombatRuntime runtime = new RoomCombatRuntime(
                fighter, enemies, openWorld, "room-b42-cap", () -> true, () -> 0.99)) {
            runtime.addHitEventListener(hits::add);

            // Day 8 dot x 9 quai = 72 hit trong 0.08s (vuot tran 64 visual impacts)
            long attackId = 1L;
            float time = 0f;
            for (int wave = 0; wave < 8; wave++) {
                time += 0.01f;
                for (EnemyCombatEntity enemy : enemies) {
                    runtime.queueDamage(DamageEvent.fixed(
                            fighter.getId(), enemy.getId(), attackId++, 5f, 0f, 1f, DamageType.PHYSICAL, time));
                }
                runtime.update(0.01f, time);
            }

            assertEquals(72, hits.size(), "Khong duoc bo sot hit khi vuot tran 64 hieu ung");
            assertTrue(runtime.visuals().impacts().size() <= 64, "Visual impact van giu tran <= 64");
            for (EnemyCombatEntity enemy : enemies) {
                assertEquals(74 - 40, enemy.getHp(), "Moi quai phai mat du 8 * 5 = 40 HP");
            }
        }
    }

    @Test
    void b42ProjectilePoolHandlesNineMobBarrageWithoutLeak() {
        GridCollisionWorld openWorld = openWorld(20, 20);
        CombatEntity player = createPlayer("mage", new WorldPoint(2f, 2f));

        Map<Long, CombatEntity> entities = new LinkedHashMap<>();
        entities.put(player.getId(), player);
        List<EnemyCombatEntity> shooters = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            EnemyCombatEntity mob = EntityFactory.createEnemy(
                    5000L + i, i % 2 == 0 ? "cinder_archer" : "lost_acolyte", 3, 10f + (i % 3), 10f + (i / 3));
            shooters.add(mob);
            entities.put(mob.getId(), mob);
        }

        CombatSystem combatSystem = new CombatSystem(() -> 0.99);
        try (RoomProjectiles projectiles = new RoomProjectiles(openWorld, entities, combatSystem)) {
            long attackId = 100L;
            float time = 0f;
            // 10 loat ban x 9 quai = 90 vien dan, ban thang len tren de het tam / cham tuong
            for (int volley = 0; volley < 10; volley++) {
                for (EnemyCombatEntity mob : shooters) {
                    assertTrue(projectiles.launchRaw(
                            mob, attackId++, mob.getWorldPosition(), new Vector2(0f, 1f),
                            8f, 0.12f, 6f, 10, DamageType.PHYSICAL, time));
                }
                time += 1.0f;
                projectiles.update(time - 1.0f, time);
            }

            RoomProjectiles.PoolStats stats = projectiles.stats();
            assertEquals(90, stats.obtained());
            assertEquals(90, stats.returned(), "Tat ca dan het tam/cham tuong phai tra ve pool");
            assertEquals(0, stats.active());
            assertTrue(stats.created() <= 16, "Pool phai tai su dung object thay vi cap phat moi 90 lan");
        }
    }

    private static GridCollisionWorld openWorld(int w, int h) {
        boolean[][] solid = new boolean[w][h];
        for (int x = 0; x < w; x++) {
            solid[x][0] = true;
            solid[x][h - 1] = true;
        }
        for (int y = 0; y < h; y++) {
            solid[0][y] = true;
            solid[w - 1][y] = true;
        }
        return new GridCollisionWorld(w, h, solid);
    }

    private static CombatEntity createPlayer(String characterId, WorldPoint spawn) {
        CampaignSession campaign = new CampaignSession(new ProfileDto());
        boolean mage = "mage".equals(characterId);
        campaign.startNewCampaign(characterId, "chapter_3", "c3_r3",
                mage ? "staff_bronze" : "sword_bronze",
                mage ? new VitalsDto(85, 100, 80) : new VitalsDto(120, 40, 100));
        return PlayableCharacterFactory.create(campaign, spawn);
    }
}