package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.HazardZone;
import io.github.pyralis.world.RaycastHit;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class PartCPhase5HazardCycleTest {

    private static final float DT = 1f / 60f;

    @Test
    void c5_1_forRoomExpandsToFiveThreeByThreeHazardsWithUpdatedTimings() {
        HazardZone authored = new HazardZone("hazard-4x4-center", 14f, 8f, 4f, 4f);
        HazardCycleController c2 = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID),
                List.of(authored),
                2026L
        );

        assertEquals(5, c2.views().size());
        assertEquals(0.55f, c2.config().warningDuration(), 1e-4f);
        assertEquals(0.40f, c2.config().activeDuration(), 1e-4f);
        assertEquals(3.00f, c2.config().recoverDuration(), 1e-4f);
        for (HazardStateView view : c2.views()) {
            assertEquals(3f, view.zone().width(), 1e-4f);
            assertEquals(3f, view.zone().height(), 1e-4f);
            assertEquals(HazardStateView.Phase.WAITING, view.phase());
        }

        HazardCycleConfig c3Config = HazardCycleConfig.forChapter(3);
        assertEquals(0.50f, c3Config.warningDuration(), 1e-4f);
        assertEquals(0.40f, c3Config.activeDuration(), 1e-4f);
        assertEquals(2.50f, c3Config.recoverDuration(), 1e-4f);
    }

    @Test
    void c5_1_fiveThreeByThreeHazardsSpawnNearMovingPlayerWithoutClippingWalls() {
        CollisionWorld collision = borderedRoomCollision(32, 20);
        HazardZone authored = new HazardZone("hazard-4x4-center", 14f, 8f, 4f, 4f);

        HazardCycleController controller = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID),
                List.of(authored),
                collision,
                2026L
        );
        EventRecorder sink = new EventRecorder();

        float playerX = 8f, playerY = 10f;
        float simTime = 0f;
        int ticks = Math.round(18f / DT);
        Set<Long> uniqueAttackIds = new HashSet<>();

        for (int i = 0; i < ticks; i++) {
            float dirX = ((i / 180) % 2 == 0) ? 1f : -1f;
            playerX = Math.max(4f, Math.min(26f, playerX + dirX * 3.25f * DT));
            simTime += DT;
            controller.update(DT, simTime, playerX, playerY, dirX, 0f, sink);

            for (HazardStateView view : controller.views()) {
                HazardZone z = view.zone();
                assertEquals(3f, z.width(), 1e-4f);
                assertEquals(3f, z.height(), 1e-4f);
                Rectangle bounds = new Rectangle(z.x(), z.y(), z.width(), z.height());
                assertFalse(collision.isBlocked(bounds),
                        "Bẫy 3x3 không được đè tường: " + z);
                if (view.isActive()) {
                    assertTrue(view.attackId() > 0L);
                }
            }
        }

        assertTrue(sink.warnings.size() >= 15, "5 bẫy trong 18s phải kích hoạt ít nhất 15 đợt");
        assertTrue(sink.activeStarts.size() >= 15);
        for (ActiveStartEvent e : sink.activeStarts) {
            assertTrue(uniqueAttackIds.add(e.attackId()), "Mỗi lượt ACTIVE phải có attackId duy nhất");
            assertEquals(0.40f, e.duration(), 1e-4f);
            assertEquals(DamageType.MAGICAL, e.damageType());
        }

        long relocatedCount = sink.warnings.stream()
                .filter(ev -> Math.abs(ev.zone().x() - 14f) > 0.1f || Math.abs(ev.zone().y() - 8f) > 0.1f)
                .count();
        assertTrue(relocatedCount >= 10, "Bẫy phải dịch chuyển theo vùng di chuyển của nhân vật");
    }

    @Test
    void c5_1_pauseClearRetryAndBossExclusionStillHold() {
        HazardZone zone = new HazardZone("hazard-4x4-center", 14f, 8f, 4f, 4f);
        for (String bossRoomId : List.of("c1_r4", "c2_r4", "c3_r4")) {
            assertTrue(HazardCycleController.forRoom(RoomCatalog.room(bossRoomId), List.of(zone), 99L).isEmpty());
        }

        HazardCycleController controller = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID), List.of(zone), 7L);
        EventRecorder sink = new EventRecorder();

        controller.update(0.4f, 0.4f, sink);
        List<HazardStateView> snapshotBeforePause = controller.views();
        controller.setPaused(true);
        controller.update(5.0f, 5.4f, sink);
        assertEquals(snapshotBeforePause, controller.views());

        controller.setPaused(false);
        controller.deactivateOnRoomClear();
        assertTrue(controller.isClosed());
        assertFalse(controller.hasActiveHazard());
        int warnsAfterClose = sink.warnings.size();
        controller.update(5.0f, 10.4f, sink);
        assertEquals(warnsAfterClose, sink.warnings.size());

        controller.reset();
        assertFalse(controller.isClosed());
        assertEquals(5, controller.views().size());
        assertTrue(controller.views().stream().allMatch(v -> v.phase() == HazardStateView.Phase.WAITING));
    }

    @Test
    void c5_1_loadsAuthoredNormalFourBarsAndProducesDeterministicReplayForSameSeed() throws Exception {
        Path mapPath = GameAssetDirectory.locate().resolve("maps/normal-four-bars.tmx");
        String xml = Files.readString(mapPath, StandardCharsets.UTF_8);
        int h = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int ts = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");
        List<HazardZone> authoredZones = parseHazards(xml, h, ts);
        assertFalse(authoredZones.isEmpty());

        HazardCycleController a = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID), authoredZones, 12345L);
        HazardCycleController b = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID), authoredZones, 12345L);

        float simTime = 0f;
        for (int i = 0; i < 300; i++) {
            simTime += DT;
            a.update(DT, simTime, HazardTriggerSink.NOOP);
            b.update(DT, simTime, HazardTriggerSink.NOOP);
            assertEquals(a.views(), b.views());
        }
    }

    private static CollisionWorld borderedRoomCollision(int w, int h) {
        return new CollisionWorld() {
            @Override
            public boolean isBlocked(Rectangle bounds) {
                return bounds.x < 1f || bounds.y < 1f
                        || bounds.x + bounds.width > w - 1f
                        || bounds.y + bounds.height > h - 1f;
            }

            @Override
            public Vector2 resolveMovement(Rectangle bounds, Vector2 displacement) {
                return new Vector2(displacement);
            }

            @Override
            public Optional<RaycastHit> castSegment(Vector2 start, Vector2 end, float radius) {
                return Optional.empty();
            }
        };
    }

    private static List<HazardZone> parseHazards(String xml, int h, int ts) {
        Matcher gm = Pattern.compile("<objectgroup[^>]*\\bname=\"hazards\"[^>]*>([\\s\\S]*?)</objectgroup>").matcher(xml);
        if (!gm.find()) return List.of();
        Matcher om = Pattern.compile("<object[^>]*\\bname=\"([^\"]+)\"[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*\\bwidth=\"([\\d.]+)\"[^>]*\\bheight=\"([\\d.]+)\"").matcher(gm.group(1));
        List<HazardZone> list = new ArrayList<>();
        while (om.find()) {
            float x = Float.parseFloat(om.group(2));
            float y = Float.parseFloat(om.group(3));
            float ow = Float.parseFloat(om.group(4));
            float oh = Float.parseFloat(om.group(5));
            list.add(new HazardZone(om.group(1), x / ts, h - (y + oh) / ts, ow / ts, oh / ts));
        }
        return list;
    }

    private static int extractInt(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        assertTrue(m.find());
        return Integer.parseInt(m.group(1));
    }

    private record WarningEvent(HazardZone zone, int cycle, float duration, float eventTime) {}
    private record ActiveStartEvent(HazardZone zone, int cycle, long attackId, float duration,
                                    int rawDamage, DamageType damageType, float eventTime) {}

    private static final class EventRecorder implements HazardTriggerSink {
        final List<WarningEvent> warnings = new ArrayList<>();
        final List<ActiveStartEvent> activeStarts = new ArrayList<>();

        @Override
        public void onWarningStarted(HazardZone zone, int cycleNumber, float warningDuration, float eventTime) {
            warnings.add(new WarningEvent(zone, cycleNumber, warningDuration, eventTime));
        }

        @Override
        public void onActiveStarted(HazardZone zone, int cycleNumber, long attackId, float activeDuration,
                                    int rawDamage, DamageType damageType, float eventTime) {
            activeStarts.add(new ActiveStartEvent(zone, cycleNumber, attackId, activeDuration, rawDamage, damageType, eventTime));
        }
    }
}