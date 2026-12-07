package io.github.pyralis.combat;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.economy.PotionService;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class Phase2SurvivalTest {
    private CampaignSession campaign(String kind) {
        var c=new CampaignSession(new ProfileDto()); var stats=PlayableCharacterFactory.baseStats(kind);
        c.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",
                new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));return c;
    }
    private RoomPlaySession room(CampaignSession c,VitalsDto vitals,CombatCarryover carry) {
        var definition=RoomCatalog.room(c.getCurrentRoomId());
        var t=RoomTemplates.byId(definition.mapPath().replace("maps/","").replace(".tmx",""));
        var cells=new boolean[t.width()][t.height()];t.walls().forEach(cell->cells[cell.x()][cell.y()]=true);
        var spawns=new HashMap<String,WorldPoint>();for(int i=0;i<t.enemies().size();i++)spawns.put("enemy-0"+(i+1),t.enemies().get(i));
        return new RoomPlaySession(c,definition,new RoomGeometry(new GridCollisionWorld(t.width(),t.height(),cells),t.player(),spawns,t.portal()),vitals,carry);
    }
    private final class Fixture implements AutoCloseable {
        final CombatEntity player;
        final EnemyCombatEntity enemy=EntityFactory.createEnemy(11,"ash_soldier",1,3.5f,5.5f);
        final RoomCombatRuntime combat;
        final AtomicInteger rolls=new AtomicInteger();
        float time;
        Fixture(String kind,boolean wall) {
            player=PlayableCharacterFactory.create(campaign(kind),new WorldPoint(2.5f,5.5f));
            var cells=new boolean[24][16];if(wall)for(int y=0;y<16;y++)cells[4][y]=true;
            combat=new RoomCombatRuntime(player,List.of(enemy),new GridCollisionWorld(24,16,cells),"phase2",()->true,()->{rolls.incrementAndGet();return .9;});
        }
        void step(float delta) { step(delta,Vector2.Zero); }
        void step(float delta,Vector2 direction) { combat.move(direction,delta);time+=delta;combat.update(delta,time); }
        void incoming(long id,float timestamp,DamageType type) { combat.queueDamage(DamageEvent.fixed(11,1,id,18,0,1,type,timestamp)); }
        @Override public void close(){combat.close();}
    }
    @Test void fractionalManaAndStaminaRecoverAtTheSameRateAtDifferentTickSizesWithoutHealingHp() {
        for(String kind:List.of("fighter","mage"))for(int hz:new int[]{30,60,120}) {
            try(var f=new Fixture(kind,false)) {
                f.player.getVitals().setInitialHp(30,120);f.player.getVitals().setInitialMana(0,100);f.player.getVitals().setInitialStamina(0,100);
                for(int i=0;i<hz;i++)f.step(1f/hz);
                assertEquals(kind.equals("mage")?3:1,f.player.getVitals().getMana(),kind+hz);
                assertEquals(20,f.player.getVitals().getStamina(),kind+hz);assertEquals(30,f.player.getVitals().getHp());
                for(int i=0;i<hz;i++)f.step(1f/hz);
                assertEquals(kind.equals("mage")?6:3,f.player.getVitals().getMana(),kind+hz);
                assertEquals(30,f.player.getVitals().getHp());
            }
        }
    }
    @Test void fullBarsDoNotBankUnusedRegenerationForLaterSpending() {
        try(var f=new Fixture("mage",false)) {
            f.step(10);f.player.getVitals().modifyMana(-10,100);f.player.getVitals().modifyStamina(-20,80);
            f.step(.01f);assertEquals(90,f.player.getVitals().getMana());assertEquals(60,f.player.getVitals().getStamina());
        }
    }
    @Test void dashHasExactDistanceNormalizedDiagonalAndCanPassAnEnemyWithoutDamage() {
        for(Vector2 direction:List.of(new Vector2(1,0),new Vector2(1,1)))try(var f=new Fixture("fighter",false)) {
            var start=new Vector2(f.player.getPosition().getX(),f.player.getPosition().getY());
            assertEquals(ActionResult.SUCCESS,f.combat.requestDash(direction));assertEquals(82,f.player.getVitals().getStamina());
            for(int i=0;i<12;i++)f.step(.015f);
            assertEquals(1.62f,start.dst(new Vector2(f.player.getPosition().getX(),f.player.getPosition().getY())),.0001f);
            assertFalse(f.combat.isDashing());assertEquals(f.enemy.getMaxHp(),f.enemy.getHp());assertEquals(82,f.player.getVitals().getStamina());
        }
    }
    @Test void idleDashUsesLastLookDirectionAndLocksItDuringMovement() {
        try(var f=new Fixture("mage",false)) {
            f.combat.preview(new WorldPoint(1,5.5f));f.combat.requestDash(Vector2.Zero);
            f.step(.1f,new Vector2(0,1));assertEquals(1.6f,f.player.getPosition().getX(),.0001f);assertEquals(5.5f,f.player.getPosition().getY());
        }
    }
    @Test void wallStopsDashAndItsProtectionEarlyWithoutSlidingOrGoingOutOfBounds() {
        try(var f=new Fixture("fighter",true)) {
            f.player.getPosition().setX(3.5f);f.combat.requestDash(new Vector2(1,0));f.step(.18f);
            assertTrue(f.player.getPosition().getX()<=3.70001f);assertTrue(f.player.getPosition().getX()>3.69f);
            assertFalse(f.combat.isDashing());assertFalse(f.combat.isInvulnerable());assertTrue(f.combat.dashRemaining()>.4f);
        }
    }
    @Test void failedDashNeverSpendsAndStaminaRecoversOnlyAfterOneSecond() {
        try(var f=new Fixture("fighter",false)) {
            f.player.getVitals().setInitialStamina(17,100);assertEquals(ActionResult.NOT_ENOUGH_STAMINA,f.combat.requestDash(Vector2.X));assertEquals(17,f.player.getVitals().getStamina());
            f.player.getVitals().setInitialStamina(100,100);f.combat.requestDash(Vector2.X);
            assertEquals(ActionResult.ON_COOLDOWN,f.combat.requestDash(Vector2.X));assertEquals(82,f.player.getVitals().getStamina());
            f.step(.99f);assertEquals(82,f.player.getVitals().getStamina());f.step(.06f);assertEquals(83,f.player.getVitals().getStamina());
        }
    }
    @Test void dashCancelsBothWindupsWithoutRefundingAttackCooldownAndBlocksSkills() {
        for(String kind:List.of("fighter","mage"))try(var f=new Fixture(kind,false)) {
            assertEquals(ActionResult.SUCCESS,f.combat.requestBasicAttack(11L));assertTrue(f.combat.basicRemaining()>0);
            assertEquals(ActionResult.SUCCESS,f.combat.requestDash(Vector2.X));
            int mana=f.player.getVitals().getMana();
            assertEquals(ActionResult.BLOCKED,f.combat.requestBasicAttack(11L));
            assertEquals(ActionResult.BLOCKED,f.combat.requestSkill(new WorldPoint(10,5.5f)));assertEquals(mana,f.player.getVitals().getMana());
            f.step(.2f);assertEquals(f.enemy.getMaxHp(),f.enemy.getHp());assertTrue(f.combat.projectiles().isEmpty());assertTrue(f.combat.basicRemaining()>0);
        }
    }
    @Test void dashInvulnerabilityEndsAtPointTwelveAndHurtWindowEndsAtPointTwentyFive() {
        try(var f=new Fixture("fighter",false)) {
            f.combat.requestDash(Vector2.X);
            f.incoming(1,.179f,DamageType.PHYSICAL);f.incoming(2,.18f,DamageType.PHYSICAL);f.incoming(3,.19f,DamageType.MAGICAL);
            f.step(.20f);assertEquals(105,f.player.getVitals().getHp());assertEquals(1,f.rolls.get());
            f.incoming(4,.429f,DamageType.PHYSICAL);f.incoming(5,.43f,DamageType.PHYSICAL);f.step(.25f);
            assertEquals(90,f.player.getVitals().getHp());assertEquals(2,f.rolls.get());
        }
        try(var f=new Fixture("mage",false)) {
            f.combat.requestDash(Vector2.X);
            f.incoming(1,.119f,DamageType.PHYSICAL);f.incoming(2,.12f,DamageType.PHYSICAL);f.incoming(3,.13f,DamageType.MAGICAL);
            f.step(.18f);assertEquals(68,f.player.getVitals().getHp());assertEquals(1,f.rolls.get());
            f.incoming(4,.369f,DamageType.PHYSICAL);f.incoming(5,.37f,DamageType.PHYSICAL);f.step(.2f);
            assertEquals(51,f.player.getVitals().getHp());assertEquals(2,f.rolls.get());
        }
    }
    @Test void simultaneousHitsUseOneProtectionWindowForBothDamageTypesAndNoExtraCritRoll() {
        try(var f=new Fixture("mage",false)) {
            f.incoming(1,0,DamageType.MAGICAL);f.incoming(2,0,DamageType.PHYSICAL);f.step(.01f);
            assertEquals(70,f.player.getVitals().getHp());assertEquals(1,f.rolls.get());
            f.incoming(3,.25f,DamageType.PHYSICAL);f.step(.25f);assertEquals(53,f.player.getVitals().getHp());
        }
    }
    @Test void loadingAndEveryModalGateFreezeResourcesMovementProjectilesAndAllCooldowns() {
        try(var scene=room(campaign("mage"),null,null)) {
            scene.player().getVitals().setInitialMana(30,100);scene.tick(.4f,Vector2.X);
            assertEquals(0,scene.simulationTime());assertEquals(30,scene.player().getVitals().getMana());
            scene.tick(.4f,Vector2.Zero);scene.combat().requestSkill(new WorldPoint(20,10.5f));
            var before=scene.combat().snapshot();var shots=scene.combat().projectiles();float x=scene.player().getPosition().getX();
            scene.setGameplayBlocked(true);scene.tick(10,Vector2.X);
            assertEquals(before,scene.combat().snapshot());assertEquals(shots,scene.combat().projectiles());assertEquals(x,scene.player().getPosition().getX());
            assertEquals(ActionResult.BLOCKED,scene.combat().requestDash(Vector2.X));assertFalse(PotionService.use(scene,false));
            scene.setGameplayBlocked(false);scene.tick(1f/60f,Vector2.Zero);assertEquals(1f/60f,scene.simulationTime(),.00001f);
            assertTrue(scene.combat().skillRemaining()>3.9f);
        }
    }
    @Test void completedRoomStopsClockAndReturnsProjectilesRatherThanGivingFreeRegenOrPotions() {
        try(var scene=room(campaign("mage"),null,null)) {
            scene.tick(.8f,Vector2.Zero);scene.combat().requestSkill(new WorldPoint(20,10.5f));
            scene.enemies().forEach(e->e.receiveDamage(new DamageResult(9999)));scene.tick(.01f,Vector2.Zero);
            var carry=scene.combat().snapshot();int mana=scene.player().getVitals().getMana();float clock=scene.simulationTime();
            assertEquals(RoomState.PORTAL_READY,scene.room().getState());assertEquals(0,scene.combat().poolStats().active());
            scene.tick(30,Vector2.Zero);assertEquals(clock,scene.simulationTime());assertEquals(carry,scene.combat().snapshot());
            assertEquals(mana,scene.player().getVitals().getMana());assertFalse(PotionService.use(scene,false));
        }
    }
    @Test void potionsShareOneSecondCooldownAndRejectDashPauseFullAndInactiveWithoutConsuming() {
        try(var scene=room(campaign("mage"),null,null)) {
            scene.tick(.8f,Vector2.Zero);scene.player().getVitals().setInitialHp(20,85);scene.player().getVitals().setInitialMana(30,100);
            assertTrue(PotionService.use(scene,true));assertEquals(60,scene.player().getVitals().getHp());
            assertFalse(PotionService.use(scene,false));assertEquals(2,scene.campaign().getManaPotions());
            scene.tick(1,Vector2.Zero);scene.combat().requestDash(Vector2.X);assertFalse(PotionService.use(scene,false));
            scene.tick(.18f,Vector2.Zero);assertTrue(PotionService.use(scene,false));assertEquals(1,scene.campaign().getManaPotions());
            scene.tick(1,Vector2.Zero);scene.player().getVitals().setInitialMana(100,100);
            assertFalse(PotionService.use(scene,false));assertEquals(0,scene.combat().potionRemaining());
            scene.setGameplayBlocked(true);assertFalse(PotionService.use(scene,true));
        }
    }
    @Test void sameChapterHandoffPreservesVitalsAllCooldownsFractionsAndDelayButRetryResetsThem() {
        var c=campaign("fighter");
        try(var first=room(c,null,null)) {
            first.tick(.8f,Vector2.Zero);var enemy=first.enemies().getFirst();
            first.player().getPosition().setX(enemy.getPosition().getX()-1);first.player().getPosition().setY(enemy.getPosition().getY());
            first.player().getVitals().setInitialHp(40,120);assertTrue(PotionService.use(first,true));
            first.combat().requestSkill(new WorldPoint(15,10.5f));first.combat().requestBasicAttack(enemy.getId());first.combat().requestDash(Vector2.X);
            first.enemies().forEach(e->e.receiveDamage(new DamageResult(9999)));first.tick(.01f,Vector2.Zero);
            var carry=first.combat().snapshot();var vitals=first.currentVitals();
            assertTrue(carry.attack()>0);assertTrue(carry.skill()>0);assertTrue(carry.dash()>0);assertTrue(carry.potion()>0);assertTrue(carry.staminaDelay()>0);
            var context=first.portals().confirmTransition(c.getCampaignId(),false,c.isShopUnlocked());c.advanceToDestination(context,null);
            try(var next=room(c,vitals,carry)) {
                next.tick(.8f,Vector2.Zero);assertEquals(carry,next.combat().snapshot());
                assertEquals(vitals.hp,next.player().getVitals().getHp());assertEquals(vitals.mana,next.player().getVitals().getMana());assertEquals(vitals.stamina,next.player().getVitals().getStamina());
                next.tick(.1f,Vector2.Zero);assertEquals(carry.skill()-.1f,next.combat().skillRemaining(),.00001f);
                assertFalse(next.combat().isDashing());assertEquals(0,next.combat().poolStats().active());
            }
            c.retryChapter();try(var retry=room(c,null,null)) {
                assertEquals(120,retry.player().getVitals().getHp());assertEquals(40,retry.player().getVitals().getMana());assertEquals(100,retry.player().getVitals().getStamina());
                assertEquals(0,retry.combat().skillRemaining());assertEquals(0,retry.combat().basicRemaining());assertEquals(0,retry.combat().dashRemaining());assertEquals(0,retry.combat().potionRemaining());
            }
        }
    }
    @Test void fractionalRegenSurvivesHandoffAndCarryoverRejectsAnotherClass() {
        try(var f=new Fixture("mage",false)) {
            f.player.getVitals().setInitialMana(50,100);f.step(.2f);var carry=f.combat.snapshot();
            var player=PlayableCharacterFactory.create(campaign("mage"),new WorldPoint(2.5f,5.5f));player.getVitals().setInitialMana(50,100);
            try(var next=new RoomCombatRuntime(player,List.of(),new GridCollisionWorld(24,16,new boolean[24][16]),"new",()->true)) {
                next.restore(carry);next.update(.2f,.2f);assertEquals(51,player.getVitals().getMana());
            }
            try(var wrong=new Fixture("fighter",false)) {assertThrows(IllegalArgumentException.class,()->wrong.combat.restore(carry));}
        }
    }
    @Test void playerDeathImmediatelyReturnsLiveProjectilesAndStopsRegeneration() {
        try(var scene=room(campaign("mage"),null,null)) {
            scene.tick(.8f,Vector2.Zero);scene.combat().requestSkill(new WorldPoint(20,10.5f));assertEquals(1,scene.combat().poolStats().active());
            scene.player().receiveDamage(new DamageResult(9999));scene.tick(1,Vector2.X);
            assertEquals(RoomState.FAILED,scene.room().getState());assertEquals(0,scene.combat().poolStats().active());
            assertEquals(0,scene.simulationTime());assertEquals(70,scene.player().getVitals().getMana());
        }
    }
    @Test void fullManaPotionDiscardsOldFractionBeforeTheNextSkill() {
        try(var scene=room(campaign("mage"),null,null)) {
            scene.tick(.8f,Vector2.Zero);scene.player().getVitals().setInitialMana(70,100);scene.tick(.2f,Vector2.Zero);
            assertTrue(PotionService.use(scene,false));assertEquals(100,scene.player().getVitals().getMana());
            scene.combat().requestSkill(new WorldPoint(20,10.5f));scene.tick(.2f,Vector2.Zero);
            assertEquals(70,scene.player().getVitals().getMana());
        }
    }
    @Test void newChapterAndContinueUseCheckpointVitalsAndFreshTimers() {
        var c=campaign("mage");
        var checkpoint=c.captureCheckpointSnapshot();checkpoint.chapterId="chapter_2";checkpoint.entryRoomId="c2_r1";
        c.restoreFromCheckpoint(checkpoint);
        try(var scene=room(c,null,null)) {
            assertEquals(85,scene.player().getVitals().getHp());assertEquals(100,scene.player().getVitals().getMana());assertEquals(80,scene.player().getVitals().getStamina());
            assertEquals(0,scene.combat().skillRemaining());assertEquals(0,scene.combat().dashRemaining());assertEquals(0,scene.combat().potionRemaining());
        }
        var continued=new CampaignSession(c.getProfileSnapshot());continued.restoreFromCheckpoint(c.getCheckpointSnapshot());
        try(var scene=room(continued,null,null)) {assertEquals(100,scene.player().getVitals().getMana());assertEquals(0,scene.combat().basicRemaining());assertEquals(0,scene.combat().skillRemaining());}
    }

}