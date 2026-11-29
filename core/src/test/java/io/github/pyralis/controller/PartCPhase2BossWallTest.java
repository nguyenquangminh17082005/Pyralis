package io.github.pyralis.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.world.NavigationMap;
import java.util.List;
import org.junit.jupiter.api.Test;

class PartCPhase2BossWallTest {

    private static final int ROOM_W = 16;
    private static final int ROOM_H = 12;
    private static final float DT = 1f / 60f;

    @Test
    void boss1AndBoss3DoNotStallAtEdgesOrCornersInBothHpPhases() {
        NavigationMap bossRoom = openBossRoom();
        List<Vector2> anchors = wallAndCornerAnchors();

        for (String bossId : List.of("warden", "old_king")) {
            int chapter = "old_king".equals(bossId) ? 3 : 1;
            for (boolean phase2 : new boolean[] { false, true }) {
                for (Vector2 playerAnchor : anchors) {
                    verifyWallAndCornerScenario(bossId, chapter, phase2, new Vector2(8f, 6f), playerAnchor, bossRoom);
                }
            }
        }
    }

    @Test
    void bossStartingPinnedAtCornerRepositionsAndResumesUsefulDashes() {
        NavigationMap bossRoom = openBossRoom();
        Vector2 pinnedBoss = new Vector2(ROOM_W - 1.65f, ROOM_H - 1.65f);
        Vector2 pinnedPlayer = new Vector2(ROOM_W - 1.35f, ROOM_H - 1.35f);

        for (String bossId : List.of("warden", "old_king")) {
            int chapter = "old_king".equals(bossId) ? 3 : 1;
            for (boolean phase2 : new boolean[] { false, true }) {
                verifyWallAndCornerScenario(bossId, chapter, phase2, pinnedBoss, pinnedPlayer, bossRoom);
            }
        }
    }

    @Test
    void boss2NeverTriggersDashOrRepositionAtWallEdge() {
        EnemyCombatEntity boss2 = createBoss2AtRightEdge();
        assertNotNull(boss2, "Boss 2 definition ID not found in EnemyDefinition.");

        BossController controller = new BossController(boss2);
        NavigationMap bossRoom = openBossRoom();
        CountingSink sink = new CountingSink();
        Vector2 edgePlayer = new Vector2(ROOM_W - 1.35f, 6f);

        for (int i = 0; i < 600; i++) {
            controller.update(DT, edgePlayer, bossRoom, sink);
            assertNotEquals(BossPattern.Kind.DASH, controller.getPattern().kind(),
                    "Boss 2 must not gain a dash pattern");
            assertFalse(controller.isRepositioning(),
                    "Boss 2 must not trigger dash reposition");
        }
        assertEquals(0, sink.dashHits);
        assertTrue(sink.nonDashAttacks >= 2, "Boss 2 must still attack normally near walls");
    }

    @Test
    void freshControllerAfterRetryStartsClean() {
        NavigationMap bossRoom = openBossRoom();
        CountingSink sink = new CountingSink();
        EnemyCombatEntity firstBoss = EntityFactory.createEnemy("warden", 1, ROOM_W - 1.65f, ROOM_H - 1.65f);
        BossController first = new BossController(firstBoss);
        Vector2 cornerPlayer = new Vector2(ROOM_W - 1.35f, ROOM_H - 1.35f);

        for (int i = 0; i < 120; i++) {
            first.update(DT, cornerPlayer, bossRoom, sink);
        }

        EnemyCombatEntity retryBoss = EntityFactory.createEnemy("warden", 1, 8f, 6f);
        BossController retry = new BossController(retryBoss);
        assertEquals(BossController.BossState.TELEGRAPH, retry.getState());
        assertFalse(retry.isRepositioning());
        assertEquals(0, retry.getPatternIndex());
        assertFalse(retry.isPhase2());
    }

    private void verifyWallAndCornerScenario(String bossId, int chapter, boolean phase2,
                                             Vector2 startPos, Vector2 playerAnchor, NavigationMap map) {
        EnemyCombatEntity boss = EntityFactory.createEnemy(bossId, chapter, startPos.x, startPos.y);
        if (phase2) {
            boss.receiveDamage(boss.getMaxHp() / 2, id -> {});
        }
        BossController controller = new BossController(boss);
        CountingSink sink = new CountingSink();

        String lastPhaseKey = "";
        float phaseElapsed = 0f;
        boolean inDash = false;
        boolean passedFirstRecover = false;
        int usefulDashes = 0;
        int uselessDashesAfterRecover = 0;
        int dashHitsBeforeCast = 0;
        Vector2 dashStartPos = new Vector2();
        Vector2 dashLockedDir = new Vector2();

        int totalTicks = Math.round(24f / DT);
        for (int tick = 0; tick < totalTicks; tick++) {
            controller.update(DT, playerAnchor, map, sink);

            Vector2 pos = boss.getWorldPosition();
            assertTrue(map.canFitAt(pos.x, pos.y, boss.getHitboxSize()),
                    () -> bossId + " phase2=" + phase2 + " clipped wall at " + pos + " anchor=" + playerAnchor);

            if (controller.isRepositioning()) {
                assertEquals(BossController.BossState.RECOVER, controller.getState());
                assertEquals(0f, controller.getTelegraphProgress(), 1e-5f);
            }

            if (controller.getState() == BossController.BossState.RECOVER) {
                passedFirstRecover = true;
            }

            String phaseKey = controller.isRepositioning() ? "REPOSITION" : controller.getState().name();
            if (phaseKey.equals(lastPhaseKey)) {
                phaseElapsed += DT;
            } else {
                lastPhaseKey = phaseKey;
                phaseElapsed = DT;
            }
            float elapsed = phaseElapsed;
            assertTrue(elapsed <= 1.45f,
                    () -> bossId + " phase2=" + phase2 + " stalled in " + phaseKey
                            + " for " + elapsed + "s at " + pos + " anchor=" + playerAnchor);

            boolean nowDashing = controller.getState() == BossController.BossState.ATTACK
                    && controller.getPattern().kind() == BossPattern.Kind.DASH;
            if (nowDashing && !inDash) {
                inDash = true;
                dashStartPos.set(pos);
                dashLockedDir.set(controller.getLockedAimDir());
                dashHitsBeforeCast = sink.dashHits;
            } else if (nowDashing) {
                assertEquals(0f, controller.getLockedAimDir().dst(dashLockedDir), 1e-4f,
                        () -> bossId + " changed aim mid-dash");
            } else if (inDash) {
                inDash = false;
                float traveled = dashStartPos.dst(pos);
                int hitsThisCast = sink.dashHits - dashHitsBeforeCast;
                assertTrue(hitsThisCast <= 1,
                        () -> bossId + " dealt more than 1 hit in one dash: " + hitsThisCast);
                if (traveled >= 0.5f) {
                    usefulDashes++;
                } else if (passedFirstRecover) {
                    uselessDashesAfterRecover++;
                }
            }
        }

        int finalUseful = usefulDashes;
        int finalUseless = uselessDashesAfterRecover;
        assertEquals(0, finalUseless,
                () -> bossId + " phase2=" + phase2 + " picked useless wall dash at anchor=" + playerAnchor);
        assertTrue(finalUseful >= 2,
                () -> bossId + " phase2=" + phase2 + " completed only " + finalUseful
                        + " useful dashes (< 2) at anchor=" + playerAnchor);
    }

    private static EnemyCombatEntity createBoss2AtRightEdge() {
        for (String candidate : List.of("hierophant", "priest", "soulbound_hierophant")) {
            try {
                return EntityFactory.createEnemy(candidate, 2, ROOM_W - 1.65f, 6f);
            } catch (RuntimeException ignored) {
                // try next candidate ID
            }
        }
        return null;
    }

    private static List<Vector2> wallAndCornerAnchors() {
        float minX = 1.35f;
        float maxX = ROOM_W - 1.35f;
        float midX = ROOM_W * 0.5f;
        float minY = 1.35f;
        float maxY = ROOM_H - 1.35f;
        float midY = ROOM_H * 0.5f;
        return List.of(
                new Vector2(midX, maxY),
                new Vector2(midX, minY),
                new Vector2(minX, midY),
                new Vector2(maxX, midY),
                new Vector2(minX, maxY),
                new Vector2(maxX, maxY),
                new Vector2(minX, minY),
                new Vector2(maxX, minY)
        );
    }

    private static NavigationMap openBossRoom() {
        return new NavigationMap() {
            @Override public int getWidthInTiles() { return ROOM_W; }
            @Override public int getHeightInTiles() { return ROOM_H; }
            @Override public boolean isTileBlocked(int tileX, int tileY) {
                return tileX <= 0 || tileX >= ROOM_W - 1 || tileY <= 0 || tileY >= ROOM_H - 1;
            }
        };
    }

    private static final class CountingSink implements EnemyAttackSink {
        int dashHits;
        int nonDashAttacks;

        @Override public void onMeleeStrike(EnemyCombatEntity a, int d, DamageType t, float r) { nonDashAttacks++; }
        @Override public void onConeAttack(EnemyCombatEntity a, Vector2 dir, float ang, float r, int d, DamageType t) { nonDashAttacks++; }
        @Override public void onSpawnProjectile(EnemyCombatEntity a, Vector2 o, Vector2 dir, float s, float r, float rad, int d, DamageType t) { nonDashAttacks++; }
        @Override public void onDashImpact(EnemyCombatEntity b, int d, DamageType t) { dashHits++; }
    }
}