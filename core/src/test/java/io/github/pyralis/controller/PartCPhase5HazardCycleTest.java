package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.world.HazardZone;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class PartCPhase5HazardCycleTest {

    private static final float DT = 1f / 60f;

    @Test
    void c5_1_cycleFollowsWaitWarnActiveRecoverOrderAndFiresOncePerPhase() {
        HazardZone zone = new HazardZone("hazard-4x4-center", 14f, 8f, 4f, 4f);
        HazardCycleConfig config = HazardCycleConfig.chapter2Default();
        HazardCycleController controller = new HazardCycleController(List.of(zone), config, 2026L);
        EventRecorder sink = new EventRecorder();

        assertEquals(HazardStateView.Phase.WAITING, controller.views().getFirst().phase());
        assertEquals(0, controller.views().getFirst().cycleNumber());

        List<HazardStateView.Phase> seenTransitions = new ArrayList<>();
        HazardStateView.Phase lastPhase = controller.views().getFirst().phase();
        seenTransitions.add(lastPhase);

        // Chay dung 3 chu ky day du (3 * 4.30s = 12.90s = 774 tick o 60Hz)
        float simTime = 0f;
        int ticks = Math.round(config.totalCycleDuration() * 3f / DT);
        for (int i = 0; i < ticks; i++) {
            simTime += DT;
            controller.update(DT, simTime, sink);
            HazardStateView view = controller.views().getFirst();
            assertTrue(view.progress() >= 0f && view.progress() <= 1f);
            if (view.phase() != lastPhase) {
                seenTransitions.add(view.phase());
                lastPhase = view.phase();
            }
        }

        // Moi chu ky chi ban dung 1 canh bao, 1 lan active, 1 lan ket thuc active (khong bao gio moi frame)
        assertEquals(3, sink.warnings.size());
        assertEquals(3, sink.activeStarts.size());
        assertEquals(3, sink.activeEnds.size());

        // Kiem tra dung thu tu 4 pha qua 3 chu ky
        assertEquals(List.of(
                HazardStateView.Phase.WAITING,
                HazardStateView.Phase.WARNING, HazardStateView.Phase.ACTIVE, HazardStateView.Phase.RECOVERING, HazardStateView.Phase.WAITING,
                HazardStateView.Phase.WARNING, HazardStateView.Phase.ACTIVE, HazardStateView.Phase.RECOVERING, HazardStateView.Phase.WAITING,
                HazardStateView.Phase.WARNING, HazardStateView.Phase.ACTIVE, HazardStateView.Phase.RECOVERING, HazardStateView.Phase.WAITING
        ), seenTransitions);

        // Kiem tra thoi diem chuyen pha chinh xac cua chu ky dau tien
        assertEquals(1.80f, sink.warnings.getFirst().eventTime(), 0.02f);
        assertEquals(2.70f, sink.activeStarts.getFirst().eventTime(), 0.02f);
        assertEquals(3.15f, sink.activeEnds.getFirst().eventTime(), 0.02f);
        assertEquals(14, sink.activeStarts.getFirst().rawDamage());
        assertEquals(DamageType.MAGICAL, sink.activeStarts.getFirst().damageType());

        // Moi luot ACTIVE phai co attackId duy nhat de B5.1 chong trung hit
        Set<Long> attackIds = new HashSet<>();
        for (ActiveStartEvent e : sink.activeStarts) {
            assertTrue(e.attackId() > 0L);
            assertTrue(attackIds.add(e.attackId()));
        }
        assertTrue(HazardCycleController.ENVIRONMENTAL_SOURCE_ID < 0L);
    }

    @Test
    void c5_1_warningWindowIsFairToWalkOutFromCenterWithoutMandatoryDash() {
        float slowestPlayerSpeed = 3.25f;
        float distanceFromCenterToEdge = 2.0f; // nua canh bay 4x4
        float walkEscapeTime = distanceFromCenterToEdge / slowestPlayerSpeed; // ~0.615s

        for (int chapter : List.of(2, 3)) {
            HazardCycleConfig cfg = HazardCycleConfig.forChapter(chapter);
            assertTrue(cfg.warningDuration() >= walkEscapeTime + 0.15f,
                    "Thoi gian bao truoc C" + chapter + " phai du de di bo thoat khoi tam bay 4x4");
            assertTrue(cfg.activeDuration() <= 0.60f,
                    "Thoi gian tac dong phai ngan gon de khong chan loi lau");
        }
    }

    @Test
    void c5_1_pauseFreezesCycleClearClosesHazardAndRetryResetsCleanly() {
        HazardZone zone = new HazardZone("hazard-4x4-center", 14f, 8f, 4f, 4f);
        HazardCycleController controller = new HazardCycleController(List.of(zone), HazardCycleConfig.chapter2Default(), 7L);
        EventRecorder sink = new EventRecorder();

        // Chay vao giua pha WARNING (1.80s + 0.30s = 2.10s)
        controller.update(2.10f, 2.10f, sink);
        HazardStateView beforePause = controller.views().getFirst();
        assertEquals(HazardStateView.Phase.WARNING, beforePause.phase());
        assertEquals(1, sink.warnings.size());

        // Pause / Shop / Truyen phai dong bang hoan toan
        controller.setPaused(true);
        controller.update(10.0f, 12.10f, sink);
        assertEquals(beforePause, controller.views().getFirst());
        assertEquals(0, sink.activeStarts.size());

        // Tiep tuc chay them 0.65s -> vao ACTIVE
        controller.setPaused(false);
        controller.update(0.65f, 2.75f, sink);
        assertTrue(controller.hasActiveHazard());
        assertEquals(1, sink.activeStarts.size());

        // Phong clear -> dong ngay lap tuc, khong phat them su kien
        controller.deactivateOnRoomClear();
        assertTrue(controller.isClosed());
        assertFalse(controller.hasActiveHazard());
        assertEquals(HazardStateView.Phase.CLOSED, controller.views().getFirst().phase());
        controller.update(10.0f, 12.75f, sink);
        assertEquals(1, sink.warnings.size());
        assertEquals(1, sink.activeStarts.size());

        // Retry -> reset sach ve WAITING chu ky 0
        controller.reset();
        assertFalse(controller.isClosed());
        assertFalse(controller.isPaused());
        HazardStateView afterReset = controller.views().getFirst();
        assertEquals(HazardStateView.Phase.WAITING, afterReset.phase());
        assertEquals(0, afterReset.cycleNumber());
        assertEquals(0L, afterReset.attackId());
    }

    @Test
    void c5_1_bossRoomNeverRunsHazardsAndSeededMultiZoneStaggersDeterministically() {
        HazardZone z1 = new HazardZone("hazard-1", 10f, 8f, 4f, 4f);
        HazardZone z2 = new HazardZone("hazard-2", 18f, 8f, 4f, 4f);

        // Phong Boss (c2_r4, c3_r4) tuyet doi khong duoc chay bay du truyen zone vao
        for (String bossRoomId : List.of("c1_r4", "c2_r4", "c3_r4")) {
            HazardCycleController bossHazards = HazardCycleController.forRoom(
                    RoomCatalog.room(bossRoomId), List.of(z1, z2), 99L);
            assertTrue(bossHazards.isEmpty(), bossRoomId + " khong duoc co bay");
            assertTrue(bossHazards.views().isEmpty());
        }

        // Cung seed cho ket qua lech pha giong het nhau va khong no dong thoi tren cung tick
        HazardCycleController a = new HazardCycleController(List.of(z1, z2), HazardCycleConfig.chapter2Default(), 12345L);
        HazardCycleController b = new HazardCycleController(List.of(z1, z2), HazardCycleConfig.chapter2Default(), 12345L);
        assertEquals(a.views(), b.views());

        float simTime = 0f;
        int ticks = Math.round(10.0f / DT);
        for (int i = 0; i < ticks; i++) {
            simTime += DT;
            a.update(DT, simTime, HazardTriggerSink.NOOP);
            b.update(DT, simTime, HazardTriggerSink.NOOP);
            assertEquals(a.views(), b.views());
            long activeSimultaneously = a.views().stream().filter(HazardStateView::isActive).count();
            assertTrue(activeSimultaneously <= 1, "Hai bay lech pha khong duoc no de len nhau cung luc");
        }
    }

    @Test
    void c5_1_worksWithAuthoredFourByFourHazardInNormalFourBarsC2R2() throws Exception {
        assertEquals("c2_r2", RoomPlaySession.PHASE5_HAZARD_ROOM_ID);
        Path mapPath = GameAssetDirectory.locate().resolve("maps/normal-four-bars.tmx");
        String xml = Files.readString(mapPath, StandardCharsets.UTF_8);

        int h = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int ts = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");
        List<HazardZone> authoredZones = parseHazards(xml, h, ts);
        assertEquals(1, authoredZones.size());

        HazardCycleController controller = HazardCycleController.forRoom(
                RoomCatalog.room(RoomPlaySession.PHASE5_HAZARD_ROOM_ID), authoredZones, 2026L);
        assertFalse(controller.isEmpty());

        EventRecorder sink = new EventRecorder();
        float simTime = 0f;
        int ticks = Math.round(9.0f / DT); // > 2 chu ky
        for (int i = 0; i < ticks; i++) {
            simTime += DT;
            controller.update(DT, simTime, sink);
        }

        assertEquals(2, sink.warnings.size());
        assertEquals(2, sink.activeStarts.size());
        assertEquals(2, sink.activeEnds.size());
        assertEquals(4f, controller.views().getFirst().zone().width(), 0.01f);
        assertEquals(4f, controller.views().getFirst().zone().height(), 0.01f);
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

    private record WarningEvent(String id, int cycle, float duration, float eventTime) {}
    private record ActiveStartEvent(String id, int cycle, long attackId, float duration,
                                    int rawDamage, DamageType damageType, float eventTime) {}
    private record ActiveEndEvent(String id, int cycle, long attackId, float eventTime) {}

    private static final class EventRecorder implements HazardTriggerSink {
        final List<WarningEvent> warnings = new ArrayList<>();
        final List<ActiveStartEvent> activeStarts = new ArrayList<>();
        final List<ActiveEndEvent> activeEnds = new ArrayList<>();

        @Override
        public void onWarningStarted(HazardZone zone, int cycleNumber, float warningDuration, float eventTime) {
            warnings.add(new WarningEvent(zone.id(), cycleNumber, warningDuration, eventTime));
        }

        @Override
        public void onActiveStarted(HazardZone zone, int cycleNumber, long attackId, float activeDuration,
                                    int rawDamage, DamageType damageType, float eventTime) {
            activeStarts.add(new ActiveStartEvent(zone.id(), cycleNumber, attackId, activeDuration, rawDamage, damageType, eventTime));
        }

        @Override
        public void onActiveEnded(HazardZone zone, int cycleNumber, long attackId, float eventTime) {
            activeEnds.add(new ActiveEndEvent(zone.id(), cycleNumber, attackId, eventTime));
        }
    }
}