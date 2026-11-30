package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EnemyDefinition;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.world.CollisionNavigationAdapter;
import io.github.pyralis.world.GridCollisionWorld;
import io.github.pyralis.world.PathfindingBFS;
import io.github.pyralis.world.RoomTemplate;
import io.github.pyralis.world.RoomTemplates;
import io.github.pyralis.world.WorldPoint;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PartCPhase4SpawnAndHpTest {

    @Test
    void c4_1_normalMobEffectiveHpAppliesTenPercentOnceAndBossHpStaysUnchanged() {
        // Ash Soldier (base 45): C1=50, C2=62, C3=74
        assertEquals(50, EntityFactory.createEnemy("ash_soldier", 1, 5f, 5f).getMaxHp());
        assertEquals(62, EntityFactory.createEnemy("ash_soldier", 2, 5f, 5f).getMaxHp());
        assertEquals(74, EntityFactory.createEnemy("ash_soldier", 3, 5f, 5f).getMaxHp());

        // Cinder Archer (base 35): C1=39, C2=48, C3=58
        assertEquals(39, EntityFactory.createEnemy("cinder_archer", 1, 5f, 5f).getMaxHp());
        assertEquals(48, EntityFactory.createEnemy("cinder_archer", 2, 5f, 5f).getMaxHp());
        assertEquals(58, EntityFactory.createEnemy("cinder_archer", 3, 5f, 5f).getMaxHp());

        // Lost Acolyte (base 40): C1=44, C2=55, C3=66
        assertEquals(44, EntityFactory.createEnemy("lost_acolyte", 1, 5f, 5f).getMaxHp());
        assertEquals(55, EntityFactory.createEnemy("lost_acolyte", 2, 5f, 5f).getMaxHp());
        assertEquals(66, EntityFactory.createEnemy("lost_acolyte", 3, 5f, 5f).getMaxHp());

        // Boss HP giu nguyen bang goc (450 / 650 / 900)
        assertEquals(450, EntityFactory.createEnemy("warden", 1, 5f, 5f).getMaxHp());
        assertEquals(650, EntityFactory.createEnemy("priest", 2, 5f, 5f).getMaxHp());
        assertEquals(900, EntityFactory.createEnemy("old_king", 3, 5f, 5f).getMaxHp());

        // Khong nhan lap lai: hp ban dau khop dung effectiveMaxHp
        for (String id : List.of("ash_soldier", "cinder_archer", "lost_acolyte")) {
            EnemyDefinition def = EnemyDefinition.byId(id);
            for (int chapter = 1; chapter <= 3; chapter++) {
                EnemyCombatEntity mob = EntityFactory.createEnemy(id, chapter, 5f, 5f);
                assertEquals(EntityFactory.effectiveMaxHp(def, chapter), mob.getHp());
                assertEquals(mob.getHp(), mob.getMaxHp());
            }
        }
    }

    @Test
    void c4_1_roomCountsMatchSpecAndMatchD43ChapterTotals() {
        int[][] expectedCounts = {
                {7, 7, 8}, // Chapter 1: 22 mobs -> 286 gold / 32 souls
                {7, 8, 8}, // Chapter 2: 23 mobs -> 294 gold / 33 souls
                {8, 8, 9}  // Chapter 3: 25 mobs -> 310 gold / 35 souls
        };
        int[] expectedGold = {286, 294, 310};
        int[] expectedSouls = {32, 33, 35};

        for (int chapter = 1; chapter <= 3; chapter++) {
            int totalMobs = 0;
            for (int roomIdx = 1; roomIdx <= 3; roomIdx++) {
                RoomDefinition room = RoomCatalog.room("c" + chapter + "_r" + roomIdx);
                assertDoesNotThrow(room::validate);
                assertEquals(expectedCounts[chapter - 1][roomIdx - 1], room.enemies().size(), room.id());
                totalMobs += room.enemies().size();
            }
            RoomDefinition bossRoom = RoomCatalog.room("c" + chapter + "_r4");
            assertDoesNotThrow(bossRoom::validate);
            assertEquals(1, bossRoom.enemies().size(), bossRoom.id());

            int chapterGold = totalMobs * 8 + 3 * 10 + 80;
            int chapterSouls = totalMobs + 10;
            assertEquals(expectedGold[chapter - 1], chapterGold, "Chapter " + chapter + " gold");
            assertEquals(expectedSouls[chapter - 1], chapterSouls, "Chapter " + chapter + " souls");
        }
    }

    @Test
    void c4_2_clusteredSpawnsAreValidConnectedAndFormedInPacksOfTwoOrThree() {
        List<EntityFactory.ClusterSlot> slots = EntityFactory.getNormalRoomClusterSlots();
        assertEquals(9, slots.size());

        // Kich thuoc moi cum luon nam trong [2..3] voi moi muc so quai 7, 8, 9
        for (int count : List.of(7, 8, 9)) {
            Map<Integer, Integer> perCluster = new HashMap<>();
            for (int i = 0; i < count; i++) {
                perCluster.merge(slots.get(i).clusterIndex(), 1, Integer::sum);
            }
            assertEquals(3, perCluster.size(), "Phai co 3 cum cho count=" + count);
            for (var entry : perCluster.entrySet()) {
                assertTrue(entry.getValue() >= 2 && entry.getValue() <= 3,
                        "Cum " + entry.getKey() + " voi count=" + count + " co " + entry.getValue() + " quai");
            }
        }

        // Kiem tra tren ca 2 layout phong thuong: vua hitbox 0.6, khoang cach >= 0.8, cach player >= 4.0, lien thong
        for (String templateId : List.of("normal-l-pairs", "normal-four-bars")) {
            RoomTemplate template = RoomTemplates.byId(templateId);
            assertEquals(slots.size(), template.enemies().size(), templateId + " phai du 9 marker");

            boolean[][] cells = new boolean[template.width()][template.height()];
            template.walls().forEach(c -> cells[c.x()][c.y()] = true);
            GridCollisionWorld world = new GridCollisionWorld(template.width(), template.height(), cells);
            CollisionNavigationAdapter nav = new CollisionNavigationAdapter(world, template.width(), template.height());

            Vector2 playerStart = new Vector2(template.player().x(), template.player().y());
            Vector2 portal = new Vector2(template.portal().x(), template.portal().y());
            assertFalse(PathfindingBFS.findPath(playerStart, portal, 0.6f, nav).isEmpty(),
                    templateId + " player phai di toi duoc cong");

            for (int i = 0; i < slots.size(); i++) {
                EntityFactory.ClusterSlot slot = slots.get(i);
                WorldPoint templatePoint = template.enemies().get(i);
                assertEquals(slot.x(), templatePoint.x(), 1e-4f, templateId + " " + slot.spawnId());
                assertEquals(slot.y(), templatePoint.y(), 1e-4f, templateId + " " + slot.spawnId());

                Vector2 pos = new Vector2(slot.x(), slot.y());
                assertTrue(nav.canFitAt(pos.x, pos.y, 0.6f), templateId + " khong vua hitbox tai " + slot.spawnId());
                assertTrue(pos.dst(playerStart) >= EntityFactory.MIN_PLAYER_SPAWN_CLEARANCE,
                        templateId + " " + slot.spawnId() + " qua gan player-start");
                assertTrue(pos.dst(portal) >= 1.5f,
                        templateId + " " + slot.spawnId() + " de len cong");
                assertFalse(PathfindingBFS.findPath(pos, playerStart, 0.6f, nav).isEmpty(),
                        templateId + " " + slot.spawnId() + " khong di toi duoc player");
                assertFalse(PathfindingBFS.findPath(pos, portal, 0.6f, nav).isEmpty(),
                        templateId + " " + slot.spawnId() + " khong lien thong toi cong");

                for (int j = i + 1; j < slots.size(); j++) {
                    Vector2 other = new Vector2(slots.get(j).x(), slots.get(j).y());
                    assertTrue(pos.dst(other) >= EntityFactory.MIN_CLUSTER_SPACING,
                            templateId + " khoang cach giua " + slot.spawnId() + " va " + slots.get(j).spawnId() + " < 0.8");
                }
            }
        }
    }
}