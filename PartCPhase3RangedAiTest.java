package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EnemyDefinition;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.world.NavigationMap;
import io.github.pyralis.world.RoomTemplate;
import io.github.pyralis.world.RoomTemplates;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PartCPhase3RangedAiTest {

    private static final float DT = 1f / 60f;

    @Test
    void rangedStandsGroundAndFiresWhenClosedInWithClearLos() {
        NavigationMap open = openRoom(16, 12);
        Vector2 player = new Vector2(4.5f, 5.5f);

        for (String id : List.of("cinder_archer", "lost_acolyte")) {
            EnemyDefinition def = EnemyDefinition.byId(id);
            Vector2 start = new Vector2(6.0f, 5.5f); // cách 1.5 tile (< preferredMinRange 4.0) và phía sau hoàn toàn trống
            EnemyCombatEntity mob = EntityFactory.createEnemy(11, id, 1, start.x, start.y);
            MobController controller = new MobController(mob);
            ShotRecorder sink = new ShotRecorder();

            // Chạy 3.2s (~2 nhịp bắn)
            int ticks = Math.round(3.2f / DT);
            for (int i = 0; i < ticks; i++) {
                controller.update(DT, player, List.of(mob), open, sink);
                assertEquals(0f, mob.getWorldPosition().dst(start), 1e-4f,
                        () -> id + " khong duoc chay lui khi co LOS va trong tam");
            }

            assertTrue(sink.shots.size() >= 2, () -> id + " phai ban du >= 2 phat khi bi ap sat");
            Shot first = sink.shots.getFirst();
            assertEquals("lost_acolyte".equals(id) ? 6.5f : 8.0f, first.speed(), 1e-4f);
            assertEquals(def.attackRange(), first.range(), 1e-4f);
            assertEquals("lost_acolyte".equals(id) ? 0.18f : 0.10f, first.radius(), 1e-4f);
            assertEquals(def.basicDamageType(), first.type());
        }
    }

    @Test
    void rangedChasesFromOutsideRangeAndSettlesWithoutBoundaryJitter() {
        NavigationMap open = openRoom(20, 12);
        Vector2 player = new Vector2(4.5f, 5.5f);

        for (String id : List.of("cinder_archer", "lost_acolyte")) {
            EnemyDefinition def = EnemyDefinition.byId(id);
            float startX = player.x + def.attackRange() + 0.15f; // ngay sát mép ngoài tầm bắn
            EnemyCombatEntity mob = EntityFactory.createEnemy(12, id, 1, startX, 5.5f);
            MobController controller = new MobController(mob);
            ShotRecorder sink = new ShotRecorder();

            float prevX = startX;
            int directionFlips = 0;
            int lastDir = 0;

            // Chạy 4.0s: đuổi qua biên tầm, ổn định trong vùng hysteresis và bắn >= 2 phát liên tiếp
            int ticks = Math.round(4.0f / DT);
            for (int i = 0; i < ticks; i++) {
                controller.update(DT, player, List.of(mob), open, sink);
                float x = mob.getWorldPosition().x;
                float dx = x - prevX;
                if (Math.abs(dx) > 1e-4f) {
                    int dir = dx > 0 ? 1 : -1;
                    if (lastDir != 0 && dir != lastDir) directionFlips++;
                    lastDir = dir;
                }
                prevX = x;
            }

            assertEquals(0, directionFlips, () -> id + " bi rung doi chieu tai ranh gioi tam ban");
            assertTrue(mob.getWorldPosition().dst(player) <= def.attackRange() - 0.30f,
                    () -> id + " phai tien sau qua vung dem hysteresis de khong rung bien tam");
            assertTrue(sink.shots.size() >= 2, () -> id + " phai duy tri nhip ban on dinh sau khi vao tam");
        }
    }

    @Test
    void rangedSeeksVantageTileWhenWallBlocksLosInsideRange() {
        NavigationMap pillarRoom = new NavigationMap() {
            @Override public int getWidthInTiles() { return 16; }
            @Override public int getHeightInTiles() { return 12; }
            @Override public boolean isTileBlocked(int tileX, int tileY) {
                if (tileX <= 0 || tileX >= 15 || tileY <= 0 || tileY >= 11) return true;
                return tileX == 6 && tileY >= 4 && tileY <= 6; // bức tường ngắn che giữa player và mob
            }
        };

        Vector2 player = new Vector2(4.5f, 5.5f);
        for (String id : List.of("cinder_archer", "lost_acolyte")) {
            EnemyCombatEntity mob = EntityFactory.createEnemy(13, id, 1, 8.5f, 5.5f); // cách 4 tile nhưng bị tường che
            MobController controller = new MobController(mob);
            ShotRecorder sink = new ShotRecorder();

            assertFalse(pillarRoom.hasLineOfSight(mob.getWorldPosition(), player, controller.projectileRadius()));

            int ticks = Math.round(6.0f / DT);
            for (int i = 0; i < ticks && sink.shots.isEmpty(); i++) {
                controller.update(DT, player, List.of(mob), pillarRoom, sink);
                Vector2 pos = mob.getWorldPosition();
                assertTrue(pillarRoom.canFitAt(pos.x, pos.y, mob.getHitboxSize()),
                        () -> id + " khong duoc di xuyen tuong tai " + pos);
            }

            assertFalse(sink.shots.isEmpty(), () -> id + " phai tim duoc o ban vong qua tuong che");
            assertTrue(pillarRoom.hasLineOfSight(mob.getWorldPosition(), player, controller.projectileRadius()),
                    () -> id + " phai co LOS hop le khi ban");
        }
    }

    @Test
    void benchmarkRoomsKeepPhase3BaseEnemyStatsAndValidDeterministicSpawns() {
        // C3.2: chưa tăng HP hoặc số quái trong Phase 3
        assertEquals(45, EnemyDefinition.ASH_SOLDIER.baseHp());
        assertEquals(35, EnemyDefinition.CINDER_ARCHER.baseHp());
        assertEquals(40, EnemyDefinition.LOST_ACOLYTE.baseHp());
        assertEquals(450, EnemyDefinition.WARDEN_BOSS.baseHp());
        assertEquals(650, EnemyDefinition.PRIEST_BOSS.baseHp());
        assertEquals(900, EnemyDefinition.OLD_KING_BOSS.baseHp());

        // Kiểm tra toàn bộ phòng chuẩn của 3 chapter đều có đủ marker cố định (không random spawn)
        for (int chapter = 1; chapter <= 3; chapter++) {
            int chapterNormalMobs = 0;
            for (int roomIdx = 1; roomIdx <= 4; roomIdx++) {
                RoomDefinition def = RoomCatalog.room("c" + chapter + "_r" + roomIdx);
                String templateId = def.mapPath().replace("maps/", "").replace(".tmx", "");
                RoomTemplate template = RoomTemplates.byId(templateId);
                assertTrue(template.enemies().size() >= def.enemies().size(),
                        "Thieu marker spawn o " + def.id());
                if (roomIdx < 4) chapterNormalMobs += def.enemies().size();
            }
            assertEquals(20, chapterNormalMobs, "Moi chapter Phase 3 van giu dung 20 mob thuong");
        }
    }

    private static NavigationMap openRoom(int w, int h) {
        return new NavigationMap() {
            @Override public int getWidthInTiles() { return w; }
            @Override public int getHeightInTiles() { return h; }
            @Override public boolean isTileBlocked(int tileX, int tileY) {
                return tileX <= 0 || tileX >= w - 1 || tileY <= 0 || tileY >= h - 1;
            }
        };
    }

    private record Shot(float speed, float range, float radius, DamageType type) {}

    private static final class ShotRecorder implements EnemyAttackSink {
        final List<Shot> shots = new ArrayList<>();

        @Override public void onMeleeStrike(EnemyCombatEntity e, int d, DamageType t, float r) {}
        @Override public void onConeAttack(EnemyCombatEntity e, Vector2 dir, float a, float r, int d, DamageType t) {}
        @Override public void onDashImpact(EnemyCombatEntity e, int d, DamageType t) {}
        @Override public void onSpawnProjectile(EnemyCombatEntity e, Vector2 o, Vector2 dir,
                                                float speed, float range, float radius, int d, DamageType t) {
            shots.add(new Shot(speed, range, radius, t));
        }
    }
}