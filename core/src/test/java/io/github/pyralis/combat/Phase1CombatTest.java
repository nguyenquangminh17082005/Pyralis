package io.github.pyralis.combat;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class Phase1CombatTest {
    private CampaignSession campaign(String kind) {
        var campaign = new CampaignSession(new ProfileDto());
        var stats = PlayableCharacterFactory.baseStats(kind);
        campaign.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",
                new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta())); return campaign;
    }
    private CombatEntity hero(String kind) { return PlayableCharacterFactory.create(campaign(kind),new WorldPoint(2.5f,5.5f)); }
    private EnemyCombatEntity mob(long id,float x,float y) { return EntityFactory.createEnemy(id,"ash_soldier",1,x,y); }
    private GridCollisionWorld world(boolean wall) {
        var solid = new boolean[24][16]; if(wall) for(int y=0;y<16;y++) solid[4][y]=true;
        return new GridCollisionWorld(24,16,solid);
    }
    private RoomCombatRuntime runtime(CombatEntity player, List<? extends CombatEntity> enemies, boolean wall) {
        return new RoomCombatRuntime(player,enemies,world(wall),"test-room",()->true,()->.9);
    }
    @Test void physicalMagicalCritAndFixedRawShareTheSameFormula() {
        var target=hero("fighter"); target.getBaseStats().setDefenseDamage(20); target.getBaseStats().setDefenseMagic(50);
        target.getEquipment().equipArmor(0,0);
        assertEquals(15,DamageCalculator.calculate(18,.1f,1.5f,target,DamageType.PHYSICAL,.9));
        assertEquals(23,DamageCalculator.calculate(18,.1f,1.5f,target,DamageType.PHYSICAL,.01));
        assertEquals(12,DamageCalculator.calculate(18,.1f,1.5f,target,DamageType.MAGICAL,.9));
        assertEquals(18,DamageCalculator.calculate(18,.1f,1.5f,target,DamageType.MAGICAL,.01));
        var attacker=mob(11,3,5); attacker.getBaseStats().setBaseAttack(1000);
        var system=new CombatSystem(()->.9);
        system.queueDamage(DamageEvent.fixed(11,1,99,18,0,1,DamageType.PHYSICAL,0));
        system.processCombatTick(new CombatContext(0),Map.of(1L,target,11L,attacker));
        assertEquals(105,target.getVitals().getHp());
    }
    @Test void fighterClickHasWindupAndNeverRepeatsOrQueuesCooldownClicks() {
        var player=hero("fighter"); var mob=mob(11,3.5f,5.5f);
        try(var runtime=runtime(player,List.of(mob),false)) {
            assertEquals(ActionResult.SUCCESS,runtime.requestBasicAttack(11L));
            assertEquals(ActionResult.ON_COOLDOWN,runtime.requestBasicAttack(11L));
            runtime.update(.099f,.099f); assertEquals(mob.getMaxHp(),mob.getHp());
            runtime.update(.002f,.101f); assertEquals(mob.getMaxHp()-16,mob.getHp());
            runtime.update(2,2.101f); assertEquals(mob.getMaxHp()-16,mob.getHp());
            assertEquals(0,player.getVitals().getMana()-40);
        }
    }
    @Test void invalidRangeAndWallDoNotStartAttackAndWindupRechecksMeleeTarget() {
        var player=hero("fighter"); var mob=mob(11,5.5f,5.5f);
        try(var runtime=runtime(player,List.of(mob),false)) {
            assertEquals(ActionResult.OUT_OF_RANGE,runtime.requestBasicAttack(11L)); assertEquals(0,runtime.basicRemaining());
            mob.setWorldPosition(3.5f,5.5f); assertEquals(ActionResult.SUCCESS,runtime.requestBasicAttack(11L));
            mob.setWorldPosition(6,5.5f); runtime.update(.2f,.2f); assertEquals(mob.getMaxHp(),mob.getHp());
        }
        player=hero("mage");
        try(var runtime=runtime(player,List.of(mob),true)) {
            assertEquals(ActionResult.BLOCKED,runtime.requestBasicAttack(11L)); assertEquals(0,runtime.basicRemaining());
            runtime.update(2,2); assertTrue(runtime.projectiles().isEmpty());
        }
    }
    @Test void mageLocksLaunchDirectionAfterWindupAndDoesNotHome() {
        var player=hero("mage"); var mob=mob(11,6.5f,5.5f);
        try(var runtime=runtime(player,List.of(mob),false)) {
            assertEquals(ActionResult.SUCCESS,runtime.requestBasicAttack(11L));
            runtime.update(.119f,.119f); assertTrue(runtime.projectiles().isEmpty());
            mob.setWorldPosition(6.5f,6.5f); runtime.update(.011f,.13f);
            var shot=runtime.projectiles().getFirst(); assertTrue(shot.y()>5.5f);
            float x=shot.x(); player.getPosition().setX(1); assertEquals(x,runtime.projectiles().getFirst().x());
            mob.setWorldPosition(6.5f,3); runtime.update(.9f,1.03f);
            assertEquals(mob.getMaxHp(),mob.getHp()); assertEquals(0,runtime.poolStats().active());
            assertEquals(100,player.getVitals().getMana());
        }
    }
    @Test void deadTargetCancelsMageWindupButKeepsCooldown() {
        var player=hero("mage"); var mob=mob(11,3.5f,5.5f);
        try(var runtime=runtime(player,List.of(mob),false)) {
            runtime.requestBasicAttack(11L); mob.receiveDamage(new DamageResult(mob.getMaxHp()));
            assertFalse(mob.isAlive()); runtime.update(.13f,.13f);
            assertTrue(runtime.projectiles().isEmpty()); assertTrue(runtime.basicRemaining()>0);
        }
    }
    @Test void coneDamagesEachVisibleTargetOnceAndRespectsFacingAndWalls() {
        var player=hero("fighter");
        var a=mob(11,3.5f,5.5f); var b=mob(12,3.4f,6); var behind=mob(13,1.5f,5.5f); var hidden=mob(14,4.5f,5.5f);
        try(var runtime=runtime(player,List.of(a,b,behind,hidden),true)) {
            assertEquals(ActionResult.SUCCESS,runtime.requestSkill(new WorldPoint(7,5.5f)));
            assertEquals(26,player.getVitals().getMana());
            runtime.update(.016f,.016f); assertEquals(a.getMaxHp()-29,a.getHp()); assertEquals(b.getMaxHp()-29,b.getHp());
            assertEquals(behind.getMaxHp(),behind.getHp()); assertEquals(hidden.getMaxHp(),hidden.getHp());
            runtime.update(.1f,.116f); assertEquals(a.getMaxHp()-29,a.getHp());
            assertEquals(ActionResult.ON_COOLDOWN,runtime.requestSkill(new WorldPoint(7,5.5f)));
            assertEquals(26,player.getVitals().getMana());
        }
    }
    @Test void skillFailureAndPreviewNeverConsumeManaAndZeroAimUsesLastDirection() {
        var player=hero("mage");
        assertEquals(ActionResult.BLOCKED,new ProjectileSkill(player).tryCast(new CombatContext(0),new Position(1,0)));
        try(var runtime=runtime(player,List.of(),false)) {
            runtime.skill().getPreview(runtime.context(),new Position(1,0)); assertEquals(100,player.getVitals().getMana());
            assertEquals(ActionResult.BLOCKED,runtime.skill().tryCast(runtime.context(),new Position(Float.NaN,0)));
            assertEquals(100,player.getVitals().getMana());
            player.getVitals().modifyMana(-81,100);
            assertEquals(ActionResult.NOT_ENOUGH_MANA,runtime.requestSkill(new WorldPoint(9,5.5f))); assertEquals(0,runtime.skillRemaining());
            player.getVitals().modifyMana(81,100);
            assertEquals(ActionResult.SUCCESS,runtime.requestSkill(new WorldPoint(2.5f,5.5f)));
            runtime.update(.1f,.1f); assertTrue(runtime.projectiles().getFirst().x()>2.5f); assertEquals(76,player.getVitals().getMana());
        }
    }
    @Test void flameHitsOnlyTheFirstEnemyAndSnapshotsMetaAndWeaponAtLaunch() {
        var player=hero("mage"); player.setSkillDamageMultiplier(1.3f);
        var near=mob(11,5,5.5f); var far=mob(12,7,5.5f);
        try(var runtime=runtime(player,List.of(far,near),false)) {
            runtime.requestSkill(new WorldPoint(10,5.5f)); player.getEquipment().equipWeapon(100,0);
            runtime.update(.5f,.5f);
            assertEquals(near.getMaxHp()-31,near.getHp()); assertEquals(far.getMaxHp(),far.getHp()); assertTrue(runtime.projectiles().isEmpty());
        }
    }
    @Test void continuousSweepAtFifteenFpsStopsAtThinWallBeforeEnemy() {
        var player=hero("mage"); player.getPosition().setX(3.5f); var mob=mob(11,5.5f,5.5f);
        try(var runtime=runtime(player,List.of(mob),true)) {
            assertEquals(ActionResult.SUCCESS,runtime.requestSkill(new WorldPoint(10,5.5f)));
            runtime.update(1f/15f,1f/15f); runtime.update(1f/15f,2f/15f);
            assertEquals(mob.getMaxHp(),mob.getHp()); assertTrue(runtime.projectiles().isEmpty());
            assertEquals(76,player.getVitals().getMana());
        }
    }
    @Test void rangeClipsLargeStepBeforeCheckingTargetsAndPoolCanBeReusedFiftyTimes() {
        var player=hero("mage"); var beyond=mob(11,12.1f,5.5f);
        try(var runtime=runtime(player,List.of(beyond),false)) {
            float time=0;
            for(int i=0;i<50;i++) {
                player.getVitals().setInitialMana(100,100);
                assertEquals(ActionResult.SUCCESS,runtime.requestSkill(new WorldPoint(22,5.5f)));
                time+=4.1f; runtime.update(4.1f,time);
                assertEquals(beyond.getMaxHp(),beyond.getHp()); assertEquals(0,runtime.poolStats().active());
                assertEquals(2.5f,player.getPosition().getX());
            }
            assertEquals(1,runtime.poolStats().created()); assertEquals(50,runtime.poolStats().obtained());
            assertEquals(50,runtime.poolStats().returned());
        }
    }
    @Test void unloadReturnsLiveShotsAndRejectsCommandsFromClosedDeadOrForeignEntities() {
        var player=hero("mage"); var runtime=runtime(player,List.of(mob(11,3,5)),false);
        assertEquals(ActionResult.BLOCKED,runtime.basic(hero("mage"),mob(11,3,5),true));
        runtime.requestSkill(new WorldPoint(20,5.5f)); assertEquals(1,runtime.poolStats().active());
        runtime.close(); runtime.close(); assertEquals(0,runtime.poolStats().active()); assertEquals(1,runtime.poolStats().returned());
        assertEquals(ActionResult.BLOCKED,runtime.requestBasicAttack(11L)); assertEquals(ActionResult.BLOCKED,runtime.requestSkill(new WorldPoint(9,5)));
    }
    @Test void eachAttackTargetPairIsAppliedOnceAcrossTicksWithOneCritRoll() {
        var attacker=hero("fighter"); var target=mob(11,3,5); var rolls=new AtomicInteger();
        var system=new CombatSystem(()->{rolls.incrementAndGet();return .9;});
        var event=DamageEvent.snapshot(attacker,11,4,1,DamageType.PHYSICAL,0);
        var entities=Map.of(1L,attacker,11L,(CombatEntity)target);
        system.queueDamage(event); system.queueDamage(event); system.processCombatTick(new CombatContext(0),entities);
        system.queueDamage(event); system.processCombatTick(new CombatContext(1),entities);
        assertEquals(target.getMaxHp()-16,target.getHp()); assertEquals(1,rolls.get());
    }
    @Test void targetSelectionUsesTheExactRendererOrderAndIgnoresDeadTargets() {
        var back=mob(11,3,5.6f); var front=mob(12,3,5.4f); var tie=mob(10,3,5.4f);
        var list=new ArrayList<CombatEntity>(List.of(back,front,tie));
        assertSame(tie,Targeting.getTargetAtPosition(new Position(3,5.5f),list));
        list.sort(Targeting.DRAW_ORDER); assertSame(tie,list.getLast());
        tie.receiveDamage(new DamageResult(999)); assertSame(front,Targeting.getTargetAtPosition(new Position(3,5.5f),list));
    }
    @Test void bothClassesClearAnAuthoredRoomThroughCombatAndOpenOnePortal() {
        for(String kind:List.of("fighter","mage")) {
            var campaign=campaign(kind); var definition=RoomCatalog.room("c1_r1"); var template=RoomTemplates.byId("normal-l-pairs");
            var cells=new boolean[template.width()][template.height()]; template.walls().forEach(c->cells[c.x()][c.y()]=true);
            var spawns=new HashMap<String,WorldPoint>(); for(int i=0;i<template.enemies().size();i++) spawns.put("enemy-0"+(i+1),template.enemies().get(i));
            try(var scene=new RoomPlaySession(campaign,definition,new RoomGeometry(new GridCollisionWorld(template.width(),template.height(),cells),template.player(),spawns,template.portal()),null)) {
                scene.tick(.81f,Vector2.Zero);
                for(var enemy:scene.enemies()) {
                    scene.player().getPosition().setX(enemy.getPosition().getX()-1f);
                    scene.player().getPosition().setY(enemy.getPosition().getY());
                    int guard=0;
                    while(enemy.isAlive() && guard++<10) {
                        scene.combat().requestBasicAttack(enemy.getId());
                        for(int frame=0;frame<48;frame++) scene.tick(1f/60f,Vector2.Zero);
                    }
                    assertFalse(enemy.isAlive(),kind);
                }
                assertEquals(RoomState.PORTAL_READY,scene.room().getState()); assertNotNull(scene.portals().getActivePortalHandle());
                assertEquals(definition.enemies().size()*8+10,campaign.getGold());
                assertEquals(definition.enemies().size(),campaign.getSoulsEarnedInChapter());
                assertEquals(1,scene.portals().getDebugStats().created()); assertEquals(0,scene.combat().poolStats().active());
            }
        }
    }
    @Test void projectileChoosesEarliestHitboxContactRatherThanNearestCenter() {
        var player=hero("mage"); var small=mob(11,4.8f,5.5f);
        var large=EntityFactory.createEnemy(12,"warden",1,5f,5.5f);
        try(var runtime=runtime(player,List.of(small,large),false)) {
            runtime.requestSkill(new WorldPoint(10,5.5f)); runtime.update(.5f,.5f);
            assertEquals(427,large.getHp()); assertEquals(small.getMaxHp(),small.getHp());
        }
    }
    @Test void previewRetainsLastValidAimAndPooledProjectileResetsEveryCombatField() {
        var player=hero("mage");
        try(var runtime=runtime(player,List.of(),false)) {
            runtime.preview(new WorldPoint(1,5.5f));
            runtime.requestSkill(new WorldPoint(2.5f,5.5f)); runtime.update(.02f,.02f);
            assertTrue(runtime.projectiles().getFirst().x()<2.5f);
        }
        var p=new Projectile(); var origin=new Position(2,3);
        p.init(8,Team.PLAYER,2,DamageType.MAGICAL,origin,new Position(12,0),9);
        p.configure(99,.18f,28,.1f,1.5f,2,true);
        assertEquals(.36f,p.getHitbox().getWidth(),.00001f);
        origin.setX(8); assertEquals(2,p.getPosition().getX()); p.advance(.1f); p.reset();
        assertEquals(0,p.getOwnerId()); assertEquals(0,p.getAttackId()); assertNull(p.getTeam()); assertNull(p.getDamageType());
        assertEquals(0,p.getDistanceTraveled()); assertEquals(0,p.getDamageCoefficient()); assertEquals(0,p.getMaxRange());
        assertEquals(.2f,p.getHitbox().getWidth()); assertEquals(0,p.getPosition().getX()); assertFalse(p.skill());
    }

}
