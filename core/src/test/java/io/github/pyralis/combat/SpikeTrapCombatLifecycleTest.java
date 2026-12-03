package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.controller.*;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpikeTrapCombatLifecycleTest {
    private static final float DT = 1f / 60;
    private static final HazardZone INITIAL = new HazardZone("spike", 15, 10, 4, 4);

    private CampaignSession campaign(String kind, String room) {
        var c = new CampaignSession(new ProfileDto());
        var stats = PlayableCharacterFactory.baseStats(kind);
        c.startNewCampaign(kind, "chapter_2", "c2_r1", kind.equals("mage") ? "staff_bronze" : "sword_bronze",
                new VitalsDto(stats.getMaxHp(), stats.getMaxMana(), stats.getMaxSta()));
        while (!c.getCurrentRoomId().equals(room)) {
            String source = c.getCurrentRoomId();
            c.advanceToDestination(new TransitionContext(c.getCampaignId(), source, "chapter_2",
                    RoomCatalog.room(source).nextRoomId(), "chapter_2", false), null);
        }
        return c;
    }

    private final class Fixture implements AutoCloseable {
        final CombatEntity player;
        final HazardCycleController hazards;
        final RoomCombatRuntime combat;
        final List<CombatHitEvent> hits = new ArrayList<>();
        float time;
        Fixture(String kind) {
            player = PlayableCharacterFactory.create(campaign(kind, "c2_r2"), new WorldPoint(21, 12));
            var world = new GridCollisionWorld(32, 20, new boolean[32][20]);
            hazards = HazardCycleController.forRoom(RoomCatalog.room("c2_r2"), List.of(INITIAL), 1);
            hazards.connectMovement(HazardMovementConfig.chapter2Room2(), world,
                    () -> new WorldPoint(player.getPosition().getX(), player.getPosition().getY()));
            combat = new RoomCombatRuntime(player, List.of(), world, "spike-test", () -> true, () -> 0);
            combat.connectHazards(hazards::views);
            combat.addHitEventListener(hits::add);
        }
        void at(float x, float y) { player.getPosition().setX(x); player.getPosition().setY(y); }
        HazardStateView view() { return hazards.views().getFirst(); }
        void step(Vector2 direction) {
            combat.move(direction, DT);
            time += DT;
            hazards.update(DT, time, HazardTriggerSink.NOOP);
            combat.update(DT, time);
        }
        void step() { step(Vector2.Zero); }
        void phase(HazardStateView.Phase phase) {
            for (int i = 0; i < 300 && view().phase() != phase; i++) step();
            assertEquals(phase, view().phase());
        }
        @Override public void close() { hazards.close(); combat.close(); }
    }

    @Test void movedZoneHitsOnlyNewFootprintWithResistanceAndNoCritOrRepeat() {
        for (String kind : List.of("fighter", "mage")) try (var f = new Fixture(kind)) {
            int hp = f.player.getVitals().getHp();
            int damage = kind.equals("fighter") ? 13 : 12;
            f.phase(HazardStateView.Phase.WARNING);
            var locked = f.view().zone();
            assertTrue(locked.x() > INITIAL.x() + 1.7f);
            // Inside the old footprint but outside the moved footprint, including the whole player hitbox.
            f.at(15.4f, 12);
            f.phase(HazardStateView.Phase.ACTIVE);
            assertEquals(hp, f.player.getVitals().getHp());
            f.at(20, 12); // Inside moved footprint; outside old footprint.
            f.step();
            assertEquals(hp - damage, f.player.getVitals().getHp());
            assertEquals(1, f.hits.size());
            assertFalse(f.hits.getFirst().crit());
            assertEquals(HazardCycleController.ENVIRONMENTAL_SOURCE_ID, f.hits.getFirst().attackerId());
            assertEquals(locked, f.view().zone());
            f.at(15.4f, 12); f.step();
            f.at(20, 12);
            f.phase(HazardStateView.Phase.RECOVERING);
            assertEquals(hp - damage, f.player.getVitals().getHp());
            assertEquals(1, f.hits.size());
            // Recovery + waiting + warning cannot cause hits even when overlapping.
            f.phase(HazardStateView.Phase.WARNING);
            assertEquals(hp - damage, f.player.getVitals().getHp());
            f.phase(HazardStateView.Phase.ACTIVE);
            assertEquals(hp - damage * 2, f.player.getVitals().getHp());
        }
    }

    @Test void dashIframeConsumesTheAttemptWithoutDelayedHitInSameActivation() {
        for (String kind : List.of("fighter", "mage")) try (var f = new Fixture(kind)) {
            f.phase(HazardStateView.Phase.WARNING);
            var z = f.view().zone();
            f.at(z.x() + 2, z.y() + 2);
            while (f.view().remainingSeconds() > DT * 1.5f) f.step();
            assertEquals(ActionResult.SUCCESS, f.combat.requestDash(Vector2.X));
            int hp = f.player.getVitals().getHp();
            f.phase(HazardStateView.Phase.ACTIVE);
            assertEquals(hp, f.player.getVitals().getHp());
            // Stay inside after iframe expires: the same activation must not retry its blocked hit.
            for (int i = 0; i < 25; i++) { f.at(z.x() + 2, z.y() + 2); f.step(); }
            assertEquals(hp, f.player.getVitals().getHp());
            assertTrue(f.hits.isEmpty());
        }
    }

    @Test void hurtProtectionAlsoBlocksHazardAndNextCycleCanHitAgain() {
        try (var f = new Fixture("mage")) {
            f.phase(HazardStateView.Phase.WARNING);
            var z = f.view().zone(); f.at(z.x() + 2, z.y() + 2);
            while (f.view().remainingSeconds() > DT * 2.5f) f.step();
            f.combat.queueDamage(DamageEvent.fixed(HazardCycleController.ENVIRONMENTAL_SOURCE_ID,
                    f.player.getId(), 123, 14, 0, 1, DamageType.MAGICAL, f.time));
            f.step();
            int hp = f.player.getVitals().getHp();
            assertEquals(1, f.hits.size());
            f.phase(HazardStateView.Phase.ACTIVE);
            f.phase(HazardStateView.Phase.RECOVERING);
            assertEquals(hp, f.player.getVitals().getHp());
            f.phase(HazardStateView.Phase.ACTIVE);
            assertEquals(hp - 12, f.player.getVitals().getHp());
        }
    }

    private RoomGeometry geometry(String room) {
        var definition = RoomCatalog.room(room);
        var t = RoomTemplates.byId(definition.mapPath().replace("maps/", "").replace(".tmx", ""));
        var cells = new boolean[t.width()][t.height()];
        t.walls().forEach(cell -> cells[cell.x()][cell.y()] = true);
        var spawns = new HashMap<String, WorldPoint>();
        for (int i = 0; i < t.enemies().size(); i++) spawns.put("enemy-0" + (i + 1), t.enemies().get(i));
        return new RoomGeometry(new GridCollisionWorld(t.width(), t.height(), cells), t.player(), spawns,
                t.portal(), List.of(INITIAL));
    }

    private RoomPlaySession session(CampaignSession campaign) {
        return new RoomPlaySession(campaign, RoomCatalog.room(campaign.getCurrentRoomId()),
                geometry(campaign.getCurrentRoomId()), null);
    }

    private void phase(RoomPlaySession s, HazardStateView.Phase phase) {
        for (int i = 0; i < 400; i++) {
            if (s.room().getState() == RoomState.ACTIVE && !s.hazardStates().isEmpty()
                    && s.hazardStates().getFirst().phase() == phase) return;
            s.tick(DT, Vector2.Zero);
        }
        fail("Did not reach " + phase);
    }

    @Test void bothClassesCanWalkEntireHitboxOutFromCenterAndNearEachMovementLimit() {
        for (String kind : List.of("fighter", "mage")) {
            // Let the trap reach each movement limit before testing escape in all four directions.
            for (WorldPoint target : List.of(new WorldPoint(8.5f,5.5f), new WorldPoint(23.5f,5.5f),
                    new WorldPoint(8.5f,14.5f), new WorldPoint(23.5f,14.5f), new WorldPoint(17,12))) {
              for (Vector2 escape : List.of(Vector2.X, new Vector2(-1, 0), Vector2.Y, new Vector2(0, -1))) {
                var c = campaign(kind, "c2_r2");
                try (var s = session(c)) {
                    s.player().getPosition().setX(target.x()); s.player().getPosition().setY(target.y());
                    if (target.x() != 17) {
                        for (int i = 0; i < 2400; i++) s.tick(DT, Vector2.Zero);
                    }
                    phase(s, HazardStateView.Phase.WARNING);
                    var z = s.hazardStates().getFirst().zone();
                    if (target.x() != 17) {
                        assertEquals(target.x() < 17 ? 9 : 19, z.x(), .001f);
                        assertEquals(target.y() < 12 ? 6 : 10, z.y(), .001f);
                    }
                    s.player().getPosition().setX(z.x() + 2); s.player().getPosition().setY(z.y() + 2);
                    int hp = s.player().getVitals().getHp();
                    int ticks = 0;
                    // If the phase was entered partway through, wait one more cycle for a full warning.
                    if (s.hazardStates().getFirst().remainingSeconds() < .88f) {
                        // Move outside safely before waiting; then return to the next locked center.
                        s.player().getPosition().setX(target.x()); s.player().getPosition().setY(target.y());
                        phase(s, HazardStateView.Phase.RECOVERING);
                        phase(s, HazardStateView.Phase.WARNING);
                        z = s.hazardStates().getFirst().zone();
                        s.player().getPosition().setX(z.x() + 2); s.player().getPosition().setY(z.y() + 2);
                    }
                    while (s.hazardStates().getFirst().isWarning() && ticks++ < 60) s.tick(DT, escape);
                    assertTrue(ticks <= 55);
                    assertFalse(RoomPlaySession.hitbox(s.player()).overlaps(z.bounds()), "Full hitbox must escape");
                    assertFalse(s.geometry().collision().isBlocked(RoomPlaySession.hitbox(s.player())));
                    phase(s, HazardStateView.Phase.RECOVERING);
                    assertEquals(hp, s.player().getVitals().getHp());
                }
              }
            }
        }
    }

    @Test void overlaysFreezeEveryPhaseAndClearClosesHazardWithoutFurtherCuesOrHits() {
        for (var phase : List.of(HazardStateView.Phase.WAITING, HazardStateView.Phase.WARNING,
                HazardStateView.Phase.ACTIVE, HazardStateView.Phase.RECOVERING)) {
            var c = campaign("fighter", "c2_r2");
            try (var s = session(c)) {
                var cues = new ArrayList<String>();
                s.setHazardTriggerSink(new HazardTriggerSink() {
                    @Override public void onWarningStarted(HazardZone z, int cycle, float duration, float time) { cues.add("warn"); }
                    @Override public void onActiveStarted(HazardZone z, int cycle, long id, float duration,
                            int damage, DamageType type, float time) { cues.add("active"); }
                });
                phase(s, phase);
                var snapshot = s.hazardStates(); int hp = s.player().getVitals().getHp();
                int cueCount = cues.size(); float time = s.simulationTime();
                s.setGameplayBlocked(true);
                s.tick(10, Vector2.X);
                assertEquals(snapshot, s.hazardStates()); assertEquals(time, s.simulationTime());
                assertEquals(hp, s.player().getVitals().getHp()); assertEquals(cueCount, cues.size());
                s.setGameplayBlocked(false);
                s.enemies().forEach(e -> e.receiveDamage(new DamageResult(9999)));
                s.tick(0, Vector2.Zero);
                assertEquals(RoomState.PORTAL_READY, s.room().getState());
                assertTrue(s.hazardStates().getFirst().isClosed());
                int gold = c.getGold(); int souls = c.getSoulsEarnedInChapter();
                assertEquals(74, gold); assertEquals(8, souls); // Eight mobs, one clear bonus, no trap loot.
                s.tick(10, Vector2.Zero);
                assertEquals(cueCount, cues.size()); assertEquals(hp, s.player().getVitals().getHp());
                assertEquals(gold, c.getGold()); assertEquals(souls, c.getSoulsEarnedInChapter());
            }
        }
    }

    @Test void lethalTrapWinsOverSimultaneousClearAndRetryCreatesFreshChapterRoom() {
        var c = campaign("fighter", "c2_r2");
        var old = session(c);
        try {
            phase(old, HazardStateView.Phase.WARNING);
            var z = old.hazardStates().getFirst().zone();
            old.player().getPosition().setX(z.x() + 2); old.player().getPosition().setY(z.y() + 2);
            old.player().getVitals().setInitialHp(1, old.player().getBaseStats().getMaxHp());
            while (old.hazardStates().getFirst().remainingSeconds() > DT * 1.5f) old.tick(DT, Vector2.Zero);
            old.enemies().forEach(e -> e.receiveDamage(new DamageResult(9999)));
            old.tick(DT, Vector2.Zero);
            assertEquals(RoomState.FAILED, old.room().getState());
            assertTrue(old.hazardStates().getFirst().isClosed());
            assertNull(old.portals().getActivePortalHandle());
            assertEquals(0, c.getGold()); assertEquals(0, c.getSoulsEarnedInChapter());
            c.retryChapter(); old.close();
            assertEquals("c2_r1", c.getCurrentRoomId());
            try (var retried = session(c)) {
                assertTrue(retried.hazardStates().isEmpty());
                assertEquals(retried.player().getBaseStats().getMaxHp(), retried.player().getVitals().getHp());
                var frozen = old.hazardStates(); old.tick(10, Vector2.Zero);
                assertEquals(frozen, old.hazardStates());
            }
        } finally { old.close(); }
        // Re-entering the hazard room creates a new instance and restores initial coordinates/cycle.
        try (var fresh = session(campaign("fighter", "c2_r2"))) {
            var view = fresh.hazardStates().getFirst();
            assertEquals(INITIAL, view.zone()); assertEquals(0, view.cycleNumber());
            assertEquals(HazardStateView.Phase.WAITING, view.phase());
        }
    }

    @Test void otherRoomsAndBossesIgnoreAuthoredHazards() {
        for (String room : List.of("c2_r1", "c2_r3", "c2_r4")) {
            try (var s = session(campaign("mage", room))) {
                s.tick(10, Vector2.Zero);
                assertTrue(s.hazardStates().isEmpty(), room);
            }
        }
    }
}
