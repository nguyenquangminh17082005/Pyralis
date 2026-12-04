package io.github.pyralis.combat;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.controller.*;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class Phase3EnemyTest {
    private static GridCollisionWorld world(boolean wall) {
        var cells=new boolean[30][22];for(int x=0;x<30;x++){cells[x][0]=true;cells[x][21]=true;}
        for(int y=0;y<22;y++){cells[0][y]=true;cells[29][y]=true;if(wall)cells[8][y]=true;}
        return new GridCollisionWorld(30,22,cells);
    }
    private static CollisionNavigationAdapter nav(GridCollisionWorld world) {return new CollisionNavigationAdapter(world,30,22);}
    private CampaignSession campaign(String kind){
        var c=new CampaignSession(new ProfileDto());var s=PlayableCharacterFactory.baseStats(kind);
        c.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",new VitalsDto(s.getMaxHp(),s.getMaxMana(),s.getMaxSta()));return c;
    }
    private final class Fight implements AutoCloseable {
        final CombatEntity player=PlayableCharacterFactory.create(campaign("fighter"),new WorldPoint(4.5f,5.5f));
        final List<EnemyCombatEntity> enemies;final RoomCombatRuntime combat;final List<io.github.pyralis.audio.CombatAudioEvent> audio=new ArrayList<>();float time;
        Fight(String id,float x,float y,boolean wall){this(List.of(EntityFactory.createEnemy(11,id,1,x,y)),wall);}
        Fight(List<EnemyCombatEntity> enemies,boolean wall){
            this.enemies=enemies;var geometry=world(wall);combat=new RoomCombatRuntime(player,enemies,geometry,"phase3",()->true,()->.9);
            combat.connectEnemies(enemies,nav(geometry));combat.setAudioEventListener(audio::add);
        }
        void step(float seconds){int ticks=Math.max(1,(int)Math.ceil(seconds*60));for(int i=0;i<ticks;i++){float delta=seconds/ticks;combat.move(Vector2.Zero,delta);time+=delta;combat.update(delta,time);}}
        EnemyStateView state(){return combat.enemyStates().getFirst();}
        @Override public void close(){combat.close();}
    }
    private static class Sink implements EnemyAttackSink {
        final List<String> attacks=new ArrayList<>();final List<Integer> raw=new ArrayList<>();final List<Float> angles=new ArrayList<>();int dashHits;
        public void onMeleeStrike(EnemyCombatEntity e,int d,DamageType t,float r){attacks.add("melee");raw.add(d);}
        public void onConeAttack(EnemyCombatEntity e,Vector2 v,float a,float r,int d,DamageType t){attacks.add("cone");raw.add(d);}
        public void onSpawnProjectile(EnemyCombatEntity e,Vector2 o,Vector2 v,float s,float r,float radius,int d,DamageType t){attacks.add("shot");raw.add(d);angles.add(v.angleDeg());assertEquals(5,s);assertEquals(10,r);assertEquals(DamageType.MAGICAL,t);}
        public void onDashImpact(EnemyCombatEntity e,int d,DamageType t){dashHits++;raw.add(d);assertEquals(DamageType.PHYSICAL,t);}
    }
    @Test void detectionAndProvocationPersistOutsideEightTiles() {
        try(var f=new Fight("ash_soldier",20.5f,5.5f,false)){
            f.step(.2f);assertEquals("IDLE",f.state().state());assertEquals(20.5f,f.enemies.getFirst().getPosition().getX());
            f.enemies.getFirst().setProvoked(true);f.step(.3f);assertNotEquals("IDLE",f.state().state());assertTrue(f.enemies.getFirst().getPosition().getX()<20.5f);
            f.player.getPosition().setX(1.5f);f.step(.3f);assertNotEquals("IDLE",f.state().state());
        }
    }
    @Test void soldierWaitsFullTelegraphThenHitsOnceAndCanBeDodged() {
        try(var f=new Fight("ash_soldier",5.5f,5.5f,false)){
            f.step(2f/60f);assertEquals("TELEGRAPH",f.state().state());assertNotNull(f.state().telegraph());
            f.step(.399f);assertEquals(120,f.player.getVitals().getHp());f.step(.002f);assertEquals(112,f.player.getVitals().getHp());
            assertEquals("RECOVER",f.state().state());f.step(.5f);assertEquals(112,f.player.getVitals().getHp());
        }
        try(var f=new Fight("ash_soldier",5.5f,5.5f,false)){
            f.step(.05f);f.player.getPosition().setY(9.5f);f.step(.5f);assertEquals(120,f.player.getVitals().getHp());
        }
    }
    @Test void bothRangedTypesUseRawDamageTypeAndVisiblePoolProjectiles() {
        for(String id:List.of("cinder_archer","lost_acolyte"))try(var f=new Fight(id,9.5f,5.5f,false)){
            f.player.getBaseStats().setDefenseDamage(100);f.player.getBaseStats().setDefenseMagic(0);f.player.getEquipment().equipArmor(0,0);
            f.step(.75f);assertFalse(f.combat.projectiles().isEmpty(),id);var shot=f.combat.projectiles().getFirst();
            assertEquals(id.equals("cinder_archer")?DamageType.PHYSICAL:DamageType.MAGICAL,shot.type());
            assertEquals(id.equals("cinder_archer")?.1f:.18f,shot.radius(),.00001f);
            f.step(.75f);assertEquals(id.equals("cinder_archer")?115:108,f.player.getVitals().getHp());
            assertTrue(f.audio.stream().anyMatch(e->e.kind()==io.github.pyralis.audio.CombatAudioEvent.Kind.ENEMY_SHOT));
        }
    }
    @Test void rangedAimTracksTelegraphThenLocksTheProjectileDirection() {
        try(var f=new Fight("cinder_archer",9.5f,5.5f,false)){
            f.step(.05f);assertEquals("TELEGRAPH",f.state().state());f.player.getPosition().setY(7.5f);f.step(.55f);
            assertFalse(f.combat.projectiles().isEmpty());var first=f.combat.projectiles().getFirst();assertTrue(first.y()>5.5f);
            f.player.getPosition().setY(2.5f);f.step(.1f);var next=f.combat.projectiles().getFirst();assertTrue(next.y()>first.y());
            f.step(.8f);assertEquals(120,f.player.getVitals().getHp());
        }
    }
    @Test void rangedRetreatChoosesReachableTilesAndCorneredRangedStillFires() {
        NavigationMap island=new NavigationMap(){
            public int getWidthInTiles(){return 12;}public int getHeightInTiles(){return 12;}
            public boolean isTileBlocked(int x,int y){return !((x>=1&&x<=3&&y>=4&&y<=6)||(x>=5&&x<=10&&y>=3&&y<=8)||(x==4&&y==5));}
        };
        assertNull(PathfindingBFS.findRangedPositionTile(new Vector2(2.5f,5.5f),new Vector2(3.5f,5.5f),4,6,1.2f,island));
        var mob=EntityFactory.createEnemy(11,"cinder_archer",1,2.5f,2.5f);var controller=new MobController(mob);var count=new int[1];
        NavigationMap corner=new NavigationMap(){public int getWidthInTiles(){return 5;}public int getHeightInTiles(){return 5;}public boolean isTileBlocked(int x,int y){return x==0||y==0||x==4||y==4;}};
        EnemyAttackSink sink=new EnemyAttackSink(){public void onMeleeStrike(EnemyCombatEntity e,int d,DamageType t,float r){}public void onConeAttack(EnemyCombatEntity e,Vector2 v,float a,float r,int d,DamageType t){}public void onDashImpact(EnemyCombatEntity e,int d,DamageType t){}public void onSpawnProjectile(EnemyCombatEntity e,Vector2 o,Vector2 v,float s,float r,float radius,int d,DamageType t){count[0]++;}};
        for(int i=0;i<100;i++)controller.update(1f/60f,new Vector2(2.5f,1.5f),List.of(mob),corner,sink);
        assertTrue(count[0]>0);
    }
    @Test void rangedStandsGroundAndFiresEvenWhenPlayerClosesIn() {
        try(var f=new Fight("cinder_archer",6,5.5f,false)){
            f.step(.75f);
            assertEquals(1.5f,f.enemies.getFirst().getWorldPosition().dst(new Vector2(4.5f,5.5f)),.001f);
            assertTrue(f.audio.stream().anyMatch(e->e.kind()==io.github.pyralis.audio.CombatAudioEvent.Kind.ENEMY_SHOT));
        }
    }
    @Test void eachAuthoredMobSpawnFindsPlayerAroundWallsWithoutCrossingCollision() {
        for(var template:RoomTemplates.all().stream().filter(t->!t.id().equals("boss-open")).toList())for(String kind:List.of("ash_soldier","cinder_archer","lost_acolyte")){
            var cells=new boolean[template.width()][template.height()];template.walls().forEach(cell->cells[cell.x()][cell.y()]=true);
            var geometry=new GridCollisionWorld(template.width(),template.height(),cells);var map=new CollisionNavigationAdapter(geometry,template.width(),template.height());
            for(var spawn:template.enemies()){
                var enemy=EntityFactory.createEnemy(11,kind,1,spawn.x(),spawn.y());enemy.setProvoked(true);var controller=new MobController(enemy);var fired=new int[1];
                EnemyAttackSink sink=new EnemyAttackSink(){public void onMeleeStrike(EnemyCombatEntity e,int d,DamageType t,float r){fired[0]++;}public void onConeAttack(EnemyCombatEntity e,Vector2 v,float a,float r,int d,DamageType t){}public void onDashImpact(EnemyCombatEntity e,int d,DamageType t){}public void onSpawnProjectile(EnemyCombatEntity e,Vector2 o,Vector2 v,float s,float r,float radius,int d,DamageType t){fired[0]++;}};
                for(int i=0;i<2100&&fired[0]==0;i++){
                    controller.update(1f/60f,new Vector2(template.player().x(),template.player().y()),List.of(enemy),map,sink);
                    assertTrue(map.canFitAt(enemy.getPosition().getX(),enemy.getPosition().getY(),enemy.getHitboxSize()),template.id()+kind);
                }
                assertTrue(fired[0]>0,template.id()+":"+kind+":"+spawn+" -> "+enemy.getWorldPosition());
            }
        }
    }
    @Test void bossesUseTheirExactPatternOrderProjectileAnglesAndFixedRawValues() {
        var map=nav(world(false));
        for(String id:List.of("warden","priest","old_king")){
            var boss=EntityFactory.createEnemy(11,id,3,4.5f,5.5f);var controller=new BossController(boss);var sink=new Sink();var target=new Vector2(8.5f,5.5f);
            controller.update(.7f,target,map,sink);
            if(id.equals("warden")){assertEquals(List.of("cone"),sink.attacks);assertEquals(16,sink.raw.getFirst());}
            else {assertEquals(id.equals("priest")?3:5,sink.attacks.size());assertTrue(sink.raw.stream().allMatch(raw->raw==12));assertEquals(id.equals("priest")?345f:330f,sink.angles.getFirst(),.001f);}
            controller.update(.9f,target,map,sink);controller.update(.7f,target,map,sink);
            if(!id.equals("priest")){controller.update(.4f,target,map,sink);assertEquals(1,sink.dashHits);assertEquals(id.equals("warden")?20:22,sink.raw.getLast());assertEquals(9.5f,boss.getPosition().getX(),.0001f);}
            else {assertEquals(11,sink.attacks.size());assertEquals(10,sink.raw.getLast());}
            if(id.equals("old_king")){controller.update(.9f,target,map,sink);controller.update(.7f,target,map,sink);assertEquals(13,sink.attacks.size());assertEquals(10,sink.raw.getLast());}
        }
    }
    @Test void bossDashStopsAtWallAndHitsAtMostOncePerCast() {
        var boss=EntityFactory.createEnemy(11,"warden",1,6.5f,5.5f);var controller=new BossController(boss);var sink=new Sink();var map=nav(world(true));var target=new Vector2(7.3f,5.5f);
        controller.update(.7f,target,map,sink);controller.update(.9f,target,map,sink);controller.update(.7f,target,map,sink);controller.update(.4f,target,map,sink);
        assertEquals(BossController.BossState.RECOVER,controller.getState());assertTrue(boss.getPosition().getX()<=7.4001f);assertEquals(1,sink.dashHits);
    }
    @Test void phaseTwoSwitchesOnceAndNextTelegraphAndRecoverUseShorterDurations() {
        var boss=EntityFactory.createEnemy(11,"warden",1,4.5f,5.5f);var controller=new BossController(boss);var sink=new Sink();var target=new Vector2(8.5f,5.5f);var map=nav(world(false));
        boss.receiveDamage(new DamageResult(225));controller.update(.1f,target,map,sink);assertTrue(controller.isPhase2());assertEquals(.55f,controller.getTelegraphDuration());assertEquals(.7f,controller.getRecoverDuration());
        controller.update(.6f,target,map,sink);controller.update(.7f,target,map,sink);assertEquals(.55f,controller.getRemaining(),.00001f);
        boss.getVitals().modifyHp(100,450);controller.update(.54f,target,map,sink);assertTrue(controller.isPhase2());assertEquals(BossController.BossState.TELEGRAPH,controller.getState());controller.update(.01f,target,map,sink);assertEquals(BossController.BossState.ATTACK,controller.getState());
    }
    @Test void fixedBossDamageDoesNotMultiplyBossAttackPowerAndVolleySoundsAreNotPerProjectile() {
        try(var f=new Fight("priest",9.5f,5.5f,false)){
            f.enemies.getFirst().getBaseStats().setBaseAttack(1000);f.step(2.1f);
            assertEquals(109,f.player.getVitals().getHp()); // 12 raw /107 magic resistance factor rounds to 11.
            long shots=f.audio.stream().filter(e->e.kind()==io.github.pyralis.audio.CombatAudioEvent.Kind.ENEMY_SHOT).count();assertEquals(1,shots);
            long warnings=f.audio.stream().filter(e->e.kind()==io.github.pyralis.audio.CombatAudioEvent.Kind.BOSS_WARNING).count();assertEquals(2,warnings);
        }
    }
    @Test void enemyProjectilesStopAtWallAndIgnoreFriendlyBodies() {
        try(var f=new Fight("priest",10.5f,5.5f,true)){f.step(2);assertEquals(120,f.player.getVitals().getHp());}
        var shooter=EntityFactory.createEnemy(11,"cinder_archer",1,10.5f,5.5f);var ally=EntityFactory.createEnemy(12,"ash_soldier",1,8.5f,5.5f);
        try(var f=new Fight(List.of(shooter,ally),false)){f.step(1.5f);assertEquals(ally.getMaxHp(),ally.getHp());assertTrue(f.player.getVitals().getHp()<120);}
    }
    @Test void deadEnemyDoesNotAttackButItsAlreadyLaunchedProjectileCanFinishFlying() {
        try(var f=new Fight("cinder_archer",9.5f,5.5f,false)){
            f.step(.75f);assertFalse(f.combat.projectiles().isEmpty());f.enemies.getFirst().receiveDamage(new DamageResult(9999));long sounds=f.audio.size();
            f.step(1);assertTrue(f.player.getVitals().getHp()<120);assertEquals("DEAD",f.state().state());assertTrue(f.audio.size()<=sounds+1);
            f.combat.close();int after=f.audio.size();f.step(2);assertTrue(f.combat.enemyStates().isEmpty());assertEquals(after,f.audio.size());assertEquals(0,f.combat.poolStats().active());
        }
    }
    @Test void crowdAtSharedSpawnSeparatesWithoutEnteringWalls() {
        var a=EntityFactory.createEnemy(11,"ash_soldier",1,6.5f,5.5f);var b=EntityFactory.createEnemy(12,"ash_soldier",1,6.5f,5.5f);
        try(var f=new Fight(List.of(a,b),false)){f.step(.25f);assertTrue(a.getWorldPosition().dst2(b.getWorldPosition())>.001f);}
    }
    private RoomPlaySession scene(CampaignSession campaign) {
        var definition=RoomCatalog.room(campaign.getCurrentRoomId());
        var template=RoomTemplates.byId(definition.mapPath().replace("maps/","").replace(".tmx",""));
        var cells=new boolean[template.width()][template.height()];template.walls().forEach(cell->cells[cell.x()][cell.y()]=true);
        var geometry=new GridCollisionWorld(template.width(),template.height(),cells);var spawns=new HashMap<String,WorldPoint>();
        for(int i=0;i<template.enemies().size();i++)spawns.put("enemy-0"+(i+1),template.enemies().get(i));
        return new RoomPlaySession(campaign,definition,new RoomGeometry(geometry,template.player(),spawns,template.portal()),null,null,
                new CollisionNavigationAdapter(geometry,template.width(),template.height()));
    }
    @Test void productionRoomWaitsForLoadingAndModalFreezesBossAndProjectiles() {
        var campaign=campaign("mage");var cp=campaign.captureCheckpointSnapshot();cp.chapterId="chapter_2";cp.entryRoomId="c2_r4";campaign.restoreFromCheckpoint(cp);
        try(var scene=scene(campaign)) {
            scene.player().getPosition().setX(14.5f);scene.tick(.79f,Vector2.Zero);assertEquals(0,scene.simulationTime());assertTrue(scene.combat().projectiles().isEmpty());
            scene.tick(.01f,Vector2.Zero);for(int i=0;i<43;i++)scene.tick(1f/60f,Vector2.Zero);
            assertEquals(3,scene.combat().poolStats().active());var projectiles=scene.combat().projectiles();var states=scene.combat().enemyStates();float time=scene.simulationTime();
            scene.setGameplayBlocked(true);scene.tick(10,Vector2.X);assertEquals(projectiles,scene.combat().projectiles());assertEquals(states,scene.combat().enemyStates());assertEquals(time,scene.simulationTime());
            scene.setGameplayBlocked(false);scene.tick(.1f,Vector2.Zero);assertNotEquals(projectiles,scene.combat().projectiles());
        }
    }
    @Test void fiftyRoomUnloadsReturnEnemyAndPlayerProjectilesWithoutInventingKillsOrRewards() {
        var campaign=campaign("mage");String oldRoom=null;long oldEnemy=0;
        for(int cycle=0;cycle<50;cycle++) {
            var scene=scene(campaign);scene.player().getPosition().setX(7.5f);scene.player().getPosition().setY(5.5f);
            if(oldRoom!=null)assertFalse(scene.room().onEnemyDied(oldRoom,oldEnemy));
            scene.tick(.8f,Vector2.Zero);scene.combat().requestSkill(new WorldPoint(7.5f,18));
            for(int i=0;i<44;i++)scene.tick(1f/60f,Vector2.Zero);
            assertTrue(scene.combat().poolStats().obtained()>0);oldRoom=scene.room().getRoomInstanceId();oldEnemy=scene.enemies().getFirst().getId();
            scene.close();scene.close();assertEquals(0,scene.combat().poolStats().active());assertEquals(scene.combat().poolStats().obtained(),scene.combat().poolStats().returned());
            assertTrue(scene.combat().enemyStates().isEmpty());assertTrue(scene.room().getDefeatedEnemyIds().isEmpty());assertEquals(0,campaign.getGold());assertEquals(0,campaign.getSoulsEarnedInChapter());
        }
    }
    @Test void mobHitDamageScalesOnceByChapterAndProjectileDeathTriggersOnlyOneRoomReward() {
        var enemy=EntityFactory.createEnemy(11,"ash_soldier",3,5.5f,5.5f);
        try(var f=new Fight(List.of(enemy),false)){f.step(.5f);assertEquals(109,f.player.getVitals().getHp());} // raw13 /118 =>11, no second chapter multiplier.
        var campaign=campaign("mage");try(var room=scene(campaign)) {
            room.tick(.8f,Vector2.Zero);var enemyTarget=room.enemies().getFirst();enemyTarget.setWorldPosition(4.5f,10.5f);
            room.player().getBaseStats().setCritRate(0);
            assertEquals(ActionResult.SUCCESS,room.combat().requestSkill(new WorldPoint(6,10.5f)));
            for(int i=0;i<30;i++)room.tick(1f/60f,Vector2.Zero);
            assertEquals(enemyTarget.getMaxHp()-24,enemyTarget.getHp());
            // Finish the current HP pool through accepted attacks, not the old assumption of two shots.
            for(int shot=0;shot<4&&enemyTarget.isAlive();shot++) {
                while(room.combat().basicRemaining()>0)room.tick(1f/60f,Vector2.Zero);
                assertEquals(ActionResult.SUCCESS,room.combat().requestBasicAttack(enemyTarget.getId()));
                for(int i=0;i<40;i++)room.tick(1f/60f,Vector2.Zero);
            }
            assertFalse(enemyTarget.isAlive());assertEquals(8,campaign.getGold());assertEquals(1,campaign.getSoulsEarnedInChapter());
            assertFalse(room.room().onEnemyDied(room.room().getRoomInstanceId(),enemyTarget.getId()));room.tick(.1f,Vector2.Zero);assertEquals(8,campaign.getGold());
        }
    }

}
