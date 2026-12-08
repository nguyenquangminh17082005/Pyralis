package io.github.pyralis.combat;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.world.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class Phase5VisualTest {
    private static final class Fixture implements AutoCloseable {
        final AtomicBoolean enabled = new AtomicBoolean(true);
        final CombatEntity player;
        final EnemyCombatEntity enemy = EntityFactory.createEnemy(11,"ash_soldier",1,3.5f,5.5f);
        final RoomCombatRuntime runtime;
        Fixture(String kind) {
            var campaign = new CampaignSession(new ProfileDto());
            var stats = PlayableCharacterFactory.baseStats(kind);
            campaign.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",
                    new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));
            player = PlayableCharacterFactory.create(campaign,new WorldPoint(2.5f,5.5f));
            runtime = new RoomCombatRuntime(player,List.of(enemy),new GridCollisionWorld(24,16,new boolean[24][16]),"p5",enabled::get,()->.9);
        }
        void step(float from,float to) { runtime.update(to-from,to); }
        @Override public void close() { runtime.close(); }
    }
    @Test void rejectedClicksCannotRestartAcceptedPoseOrExtendItsLifetime() {
        try(var f = new Fixture("fighter")) {
            assertEquals(ActionResult.BLOCKED,f.runtime.requestBasicAttack(null)); assertNull(f.runtime.visuals().pose());
            assertEquals(ActionResult.SUCCESS,f.runtime.requestBasicAttack(11L));
            var accepted = f.runtime.visuals().pose(); assertEquals("attack",accepted.animation());
            f.step(0,.05f); assertEquals(ActionResult.ON_COOLDOWN,f.runtime.requestBasicAttack(11L));
            assertSame(accepted,f.runtime.visuals().pose()); f.step(.05f,.21f); assertNull(f.runtime.visuals().pose());
        }
    }
    @Test void pauseFreezesAcceptedVisualsAndDashCancelsWindupWithoutHit() {
        try(var f = new Fixture("fighter")) {
            f.runtime.requestBasicAttack(11L); var pose = f.runtime.visuals().pose();
            f.enabled.set(false); f.step(0,10); assertSame(pose,f.runtime.visuals().pose()); assertEquals(f.enemy.getMaxHp(),f.enemy.getHp());
            f.enabled.set(true); assertEquals(ActionResult.SUCCESS,f.runtime.requestDash(new Vector2(0,1)));
            assertNull(f.runtime.visuals().pose()); f.step(0,.15f); assertEquals(f.enemy.getMaxHp(),f.enemy.getHp());
            assertTrue(f.runtime.visuals().impacts().isEmpty());
        }
    }
    @Test void hitFlashOnlyFollowsAppliedDamageAndDuplicateOrImmuneHitsCannotAddIt() {
        try(var f = new Fixture("fighter")) {
            var hit = DamageEvent.fixed(11,1,90,18,0,1,DamageType.PHYSICAL,.01f);
            f.runtime.queueDamage(hit); f.runtime.queueDamage(hit); f.step(0,.02f);
            assertEquals(1,f.runtime.visuals().impacts().size());
            f.runtime.queueDamage(DamageEvent.fixed(11,1,91,18,0,1,DamageType.PHYSICAL,.03f)); f.step(.02f,.04f);
            assertEquals(1,f.runtime.visuals().impacts().size()); f.step(.04f,.15f); assertTrue(f.runtime.visuals().impacts().isEmpty());
        }
    }
    @Test void projectileVisualSnapshotRetainsFlightDirectionAndSpawnClockWithoutOwningPoolMember() {
        try(var f = new Fixture("mage")) {
            assertEquals(ActionResult.SUCCESS,f.runtime.requestSkill(new WorldPoint(2.5f,10)));
            var shot = f.runtime.projectiles().getFirst(); assertEquals(90,shot.directionDegrees(),.01f); assertEquals(0,shot.bornAt());
            assertEquals("skill",f.runtime.visuals().pose().animation()); f.step(0,.05f);
            assertEquals(5.5f,shot.y()); assertTrue(f.runtime.projectiles().getFirst().y()>shot.y());
            f.runtime.stop(); assertNull(f.runtime.visuals().pose()); assertTrue(f.runtime.visuals().impacts().isEmpty());
            assertTrue(f.runtime.projectiles().isEmpty()); assertEquals(f.runtime.poolStats().obtained(),f.runtime.poolStats().returned());
        }
    }
    @Test void hitPresentationIsBoundedAndStopDropsAllRoomVisuals() {
        var visual = new CombatVisualState();
        for(int i=0;i<100;i++) visual.hit(i,0,0);
        assertEquals(64,visual.impacts().size()); assertEquals(36,visual.impacts().getFirst().x());
        assertThrows(UnsupportedOperationException.class,()->visual.impacts().clear());
        visual.action("skill",0,.2f); visual.clear(); assertNull(visual.pose()); assertTrue(visual.impacts().isEmpty());
    }
}
