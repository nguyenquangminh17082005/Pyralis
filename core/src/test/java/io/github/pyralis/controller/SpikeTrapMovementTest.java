package io.github.pyralis.controller;

import io.github.pyralis.world.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class SpikeTrapMovementTest {
    private final GridCollisionWorld world = new GridCollisionWorld(32, 20, new boolean[32][20]);
    private final HazardZone initial = new HazardZone("spike", 15, 10, 4, 4);
    private final AtomicReference<WorldPoint> target = new AtomicReference<>(new WorldPoint(100, 12));

    private HazardCycleController controller() {
        var controller = new HazardCycleController(List.of(initial), HazardCycleConfig.chapter2Default(), 1);
        controller.connectMovement(HazardMovementConfig.chapter2Room2(), world, target::get);
        return controller;
    }

    private void advance(HazardCycleController controller, float seconds) {
        controller.update(seconds, HazardTriggerSink.NOOP);
    }

    private HazardZone zone(HazardCycleController controller) { return controller.views().getFirst().zone(); }

    @Test void speedDiagonalTargetChangesAndNoOvershoot() {
        var c = controller();
        advance(c, .5f);
        assertEquals(15.5f, zone(c).x(), .0001f);
        target.set(new WorldPoint(11, 8));
        var before = zone(c);
        advance(c, .5f);
        assertEquals(.5f, Math.hypot(zone(c).x() - before.x(), zone(c).y() - before.y()), .0001f);
        target.set(new WorldPoint(zone(c).x() + 2.01f, zone(c).y() + 2));
        advance(c, .2f);
        assertEquals(target.get().x() - 2, zone(c).x(), .0001f);
        assertEquals(target.get().y() - 2, zone(c).y(), .0001f);
    }

    @Test void locksWarningActiveAndRetractionEvenAcrossLargeSteps() {
        var c = controller();
        var warned = new java.util.ArrayList<HazardZone>();
        c.update(2f, new HazardTriggerSink() {
            @Override public void onWarningStarted(HazardZone z, int cycle, float duration, float time) { warned.add(z); }
        });
        assertEquals(16.8f, zone(c).x(), .0001f); // Only 1.8 s WAITING, not full 2 s.
        var locked = zone(c);
        target.set(new WorldPoint(0, 0));
        advance(c, 1.15f); // ACTIVE ends at 3.15 s.
        assertEquals(locked, zone(c));
        assertEquals(locked, warned.getFirst());
        advance(c, .1f);
        assertEquals(locked, zone(c));
        advance(c, .15f); // .05 s retract + .10 s movement.
        assertEquals(.1f, Math.hypot(zone(c).x() - locked.x(), zone(c).y() - locked.y()), .0001f);
    }

    @Test void fixedTargetIsIndependentOfStepPartitionAndClampsAtRoomLimits() {
        var coarse = controller();
        var fine = controller();
        advance(coarse, 2.5f);
        for (int i = 0; i < 150; i++) advance(fine, 1f / 60);
        assertEquals(zone(coarse).x(), zone(fine).x(), .0002f);
        for (int i = 0; i < 40; i++) advance(coarse, 1);
        assertEquals(19, zone(coarse).x(), .0001f);
        assertEquals(10, zone(coarse).y(), .0001f);
        target.set(new WorldPoint(-100, -100));
        for (int i = 0; i < 60; i++) advance(coarse, 1);
        assertEquals(9, zone(coarse).x(), .0001f);
        assertEquals(6, zone(coarse).y(), .0001f);
    }

    @Test void pauseCloseAndResetRestorePositionAndCycle() {
        var c = controller();
        advance(c, .5f);
        var snapshot = c.views();
        c.setPaused(true);
        advance(c, 10);
        assertEquals(snapshot, c.views());
        c.setPaused(false);
        advance(c, .5f);
        assertEquals(16, zone(c).x(), .0001f);
        c.close();
        var closed = c.views();
        advance(c, 10);
        assertEquals(closed, c.views());
        c.reset();
        assertEquals(initial, zone(c));
        assertEquals(0, c.views().getFirst().cycleNumber());
        assertEquals(HazardStateView.Phase.WAITING, c.views().getFirst().phase());
    }

    @Test void validatesFullMovementAreaAndEscapeMargin() {
        boolean[][] walls = new boolean[32][20];
        walls[22][7] = true; // Away from initial footprint, inside movement area.
        assertThrows(IllegalArgumentException.class, () -> HazardMovementConfig.chapter2Room2()
                .validate(initial, new GridCollisionWorld(32, 20, walls)));
        walls[22][7] = false;
        walls[8][7] = true; // Escape corridor.
        assertThrows(IllegalArgumentException.class, () -> HazardMovementConfig.chapter2Room2()
                .validate(initial, new GridCollisionWorld(32, 20, walls)));
    }
}
