package io.github.pyralis.progression;

import static org.junit.jupiter.api.Assertions.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.*;
import io.github.pyralis.economy.*;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.story.*;
import io.github.pyralis.world.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Phase4CampaignTest {
    // Phase 4 approved roster: 22/23/25 normal mobs plus 10 Soul per chapter boss.
    private static final int[] CHAPTER_SOULS = {0,32,33,35};
    private static final int[] BANKED_SOULS = {0,32,65,100};
    @TempDir Path directory;
    private RoomPlaySession scene(CampaignSession campaign,VitalsDto vitals,CombatCarryover carry){
        var definition=RoomCatalog.room(campaign.getCurrentRoomId());var template=RoomTemplates.byId(definition.mapPath().replace("maps/","").replace(".tmx",""));
        var cells=new boolean[template.width()][template.height()];template.walls().forEach(cell->cells[cell.x()][cell.y()]=true);
        var geometry=new GridCollisionWorld(template.width(),template.height(),cells);var spawns=new HashMap<String,WorldPoint>();for(int i=0;i<template.enemies().size();i++)spawns.put("enemy-0"+(i+1),template.enemies().get(i));
        return new RoomPlaySession(campaign,definition,new RoomGeometry(geometry,template.player(),spawns,template.portal()),vitals,carry,new CollisionNavigationAdapter(geometry,template.width(),template.height()),()->.9);
    }
    private CampaignPilot pilot(RoomPlaySession room){
        var t=RoomTemplates.byId(room.definition().mapPath().replace("maps/","").replace(".tmx",""));
        return new CampaignPilot(new CollisionNavigationAdapter(room.geometry().collision(),t.width(),t.height()));
    }
    private TransitionContext context(CampaignSession campaign,RoomPlaySession scene,boolean shop){var def=scene.definition();return new TransitionContext(campaign.getCampaignId(),def.id(),def.chapterId(),def.nextRoomId(),def.nextChapterId()==null?def.chapterId():def.nextChapterId(),shop);}
    private void buy(CampaignSession campaign,RoomPlaySession scene){
        var shop=new ShopService(campaign,scene.room(),context(campaign,scene,true));if(!shop.open())return;
        String item;
        while((item=CampaignPilot.nextPurchase(campaign,id->shop.reason(id)==null))!=null)assertTrue(shop.purchase(item,shop.revision()).success());shop.close();
    }
    @Test void bothDefaultClassesPlayAllTwelveRoomsWithRealAiDamageAndPersistentTransactions() throws Exception {
        for(String kind:List.of("fighter","mage")){
            var repository=new SaveRepository(directory.resolve(kind));var campaign=new CampaignSession(new ProfileDto());
            var cp=campaign.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",MetaStats.fullVitals(kind,new ProfileDto()));assertTrue(repository.saveCheckpoint(campaign.getProfileSnapshot(),cp).success());
            VitalsDto vitals=null;CombatCarryover carry=null;int cleared=0;
            while(cleared<12){
                try(var room=scene(campaign,vitals,carry)){
                    int entryGold=campaign.getGold(),entrySoul=campaign.getSoulsEarnedInChapter();String weapon=campaign.getWeaponId(),armor=campaign.getArmorId();
                    var bot=pilot(room);int ticks=0;while((room.room().getState()==RoomState.LOADING||room.room().getState()==RoomState.ACTIVE)&&ticks++<180*60)bot.step(room,1f/60f);
                    System.out.println(kind+" "+room.definition().id()+" "+room.room().getState()+" hp="+room.player().getVitals().getHp()+" pot="+campaign.getHpPotions()+" t="+room.simulationTime()+" attacks="+bot.attacks+" skills="+bot.skills+" dash="+bot.dashes+" left="+room.room().getRemainingEnemyCount()+" weapon="+weapon+" armor="+armor);
                    if(room.room().getState()==RoomState.ACTIVE)System.out.println("STUCK player="+room.player().getPosition().getX()+","+room.player().getPosition().getY()+" enemies="+room.enemies().stream().filter(EnemyCombatEntity::isAlive).map(e->e.getDefinitionId()+"@"+e.getWorldPosition()+" hp="+e.getHp()).toList()+" ai="+room.combat().enemyStates());
                    assertTrue(room.room().getState()==RoomState.PORTAL_READY||room.room().getState()==RoomState.STORY,kind+" "+room.definition().id()+" "+room.room().getState()+" hp="+room.player().getVitals().getHp()+" left="+room.room().getRemainingEnemyCount());cleared++;
                    boolean boss=room.definition().type()==RoomType.BOSS;int count=room.definition().enemies().size();
                    assertEquals(entryGold+(boss?80:count*8+10),campaign.getGold());assertEquals(entrySoul+(boss?10:count),campaign.getSoulsEarnedInChapter());
                    assertEquals(weapon,campaign.getWeaponId());assertEquals(armor,campaign.getArmorId());
                    int chapter=RoomCatalog.chapterNumber(campaign.getCurrentChapterId());
                    if(room.room().getState()==RoomState.STORY){
                        var story=new BossStoryService(campaign,room.room(),repository,StoryCatalog.load());var savePath=directory.resolve(kind).resolve("save.json");var block=directory.resolve(kind).resolve("save.json.tmp");
                        String before=java.nio.file.Files.readString(savePath);java.nio.file.Files.createDirectory(block);
                        assertFalse(story.prepare().success());assertEquals(before,java.nio.file.Files.readString(savePath));assertEquals(CHAPTER_SOULS[chapter],campaign.getSoulsEarnedInChapter());java.nio.file.Files.delete(block);
                        assertTrue(story.prepare().success());assertEquals(BANKED_SOULS[chapter-1],repository.load().data().profile.soulBalance);assertTrue(repository.load().data().profile.unlockedStoryIds.contains(room.definition().bossStoryId()));
                        if(chapter==3){
                            before=java.nio.file.Files.readString(savePath);java.nio.file.Files.createDirectory(block);assertFalse(story.finish().success());assertEquals(before,java.nio.file.Files.readString(savePath));assertEquals(RoomState.STORY,room.room().getState());assertEquals(CHAPTER_SOULS[chapter],campaign.getSoulsEarnedInChapter());java.nio.file.Files.delete(block);
                        }
                        assertTrue(story.finish().success());room.tick(0,Vector2.Zero);if(room.room().getState()==RoomState.VICTORY){assertFalse(story.finish().success());break;}
                    }
                    assertEquals(1,room.portals().getDebugStats().active());int gold=campaign.getGold(),souls=campaign.getSoulsEarnedInChapter();room.tick(10,Vector2.Zero);assertEquals(gold,campaign.getGold());assertEquals(souls,campaign.getSoulsEarnedInChapter());
                    buy(campaign,room);var ctx=context(campaign,room,false);vitals=ctx.isCrossChapter()?null:room.currentVitals();carry=ctx.isCrossChapter()?null:room.combat().snapshot();
                    var transactions=new CampaignTransactions(repository);
                    if(ctx.isCrossChapter()){
                        var savePath=directory.resolve(kind).resolve("save.json");var block=directory.resolve(kind).resolve("save.json.tmp");String before=java.nio.file.Files.readString(savePath);
                        java.nio.file.Files.createDirectory(block);gold=campaign.getGold();assertFalse(transactions.advance(campaign,room.room(),ctx).success());assertEquals(before,java.nio.file.Files.readString(savePath));assertEquals(RoomState.PORTAL_READY,room.room().getState());assertEquals(gold,campaign.getGold());assertEquals(CHAPTER_SOULS[chapter],campaign.getSoulsEarnedInChapter());java.nio.file.Files.delete(block);
                    }
                    assertTrue(transactions.advance(campaign,room.room(),ctx).success());assertFalse(transactions.advance(campaign,room.room(),ctx).success());
                    if(ctx.isCrossChapter()){
                        assertEquals(BANKED_SOULS[chapter],repository.load().data().profile.soulBalance);assertEquals(0,campaign.getSoulsEarnedInChapter());assertFalse(campaign.isShopUnlocked());assertTrue(campaign.getClearedNormalRoomIds().isEmpty());
                        assertEquals(campaign.getWeaponId(),repository.load().data().checkpoint.weaponId);assertEquals(campaign.getGold(),repository.load().data().checkpoint.gold);
                        if(kind.equals("fighter")&&chapter==1){
                            var banked=repository.load().data().checkpoint.deepCopy();
                            try(var partial=scene(campaign,null,null)){
                                var partialBot=pilot(partial);for(int i=0;i<60*60&&campaign.getSoulsEarnedInChapter()==0;i++)partialBot.step(partial,1f/60f);
                                assertTrue(campaign.getSoulsEarnedInChapter()>0);for(int i=0;i<60*60&&partial.room().getState()!=RoomState.FAILED;i++)partial.tick(1f/60f,Vector2.Zero);
                                assertEquals(RoomState.FAILED,partial.room().getState());campaign.retryChapter();assertEquals(banked.gold,campaign.getGold());assertEquals(banked.weaponId,campaign.getWeaponId());assertEquals(banked.hpPotions,campaign.getHpPotions());assertEquals(BANKED_SOULS[1],campaign.getProfileSnapshot().soulBalance);assertEquals(0,campaign.getSoulsEarnedInChapter());assertFalse(campaign.isShopUnlocked());
                            }
                        }
                    }
                }
            }
            assertEquals(12,cleared);assertTrue(repository.load().data().profile.completedGame);assertNull(repository.load().data().checkpoint);assertEquals(BANKED_SOULS[3],repository.load().data().profile.soulBalance);
            var savePath=directory.resolve(kind).resolve("save.json");String before=java.nio.file.Files.readString(savePath);
            var journal=new JournalService(repository,StoryCatalog.load());for(var entry:journal.snapshot().entries()){assertTrue(entry.unlocked());assertNotNull(journal.replay(entry.story().id()));}assertEquals(before,java.nio.file.Files.readString(savePath));
            assertTrue(new UpgradeService(repository,()->true).purchase(kind,EconomyCatalog.Track.HP,0).success());assertEquals(90,repository.load().data().profile.soulBalance);
            var next=new CampaignSession(repository.load().data().profile);var newCp=next.startNewCampaign(kind,"chapter_1","c1_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",MetaStats.fullVitals(kind,next.getProfileSnapshot()));assertTrue(repository.saveCheckpoint(next.getProfileSnapshot(),newCp).success());
            var continued=new CampaignSession(repository.load().data().profile);continued.restoreFromCheckpoint(repository.load().data().checkpoint);continued.retryChapter();try(var fresh=scene(continued,null,null)){assertEquals((kind.equals("mage")?85:120)+5,fresh.player().getVitals().getHp());assertEquals(90,continued.getProfileSnapshot().soulBalance);assertEquals(0,continued.getGold());assertEquals(0,continued.getSoulsEarnedInChapter());}
        }
    }
    private RoomPlaySession winRoom(CampaignSession campaign,VitalsDto vitals,CombatCarryover carry){
        var room=scene(campaign,vitals,carry);var bot=pilot(room);for(int i=0;i<180*60&&(room.room().getState()==RoomState.LOADING||room.room().getState()==RoomState.ACTIVE);i++)bot.step(room,1f/60f);
        assertEquals(RoomState.PORTAL_READY,room.room().getState());return room;
    }
    @Test void purchasesBeforeDeathAndMenuRollbackToTheChapterEntryWithoutLosingBankedUpgrades(){
        var profile=new ProfileDto();profile.soulBalance=20;profile.upgrades.get("fighter").hp=1;
        var c=new CampaignSession(profile);var cp=c.startNewCampaign("fighter","chapter_1","c1_r1","sword_bronze",MetaStats.fullVitals("fighter",profile));var saves=new SaveRepository(directory);assertTrue(saves.saveCheckpoint(profile,cp).success());
        try(var first=winRoom(c,null,null)){
            var vitals=first.currentVitals();var carry=first.combat().snapshot();assertTrue(new CampaignTransactions(saves).advance(c,first.room(),context(c,first,false)).success());
            try(var second=winRoom(c,vitals,carry)){
                assertTrue(c.isShopUnlocked());var shop=new ShopService(c,second.room(),context(c,second,true));assertTrue(shop.open());assertTrue(shop.purchase("armor_silver",shop.revision()).success());assertEquals(12,c.getGold());assertEquals(14,c.getSoulsEarnedInChapter());
                var nextVitals=second.currentVitals();var nextCarry=second.combat().snapshot();assertTrue(new CampaignTransactions(saves).advance(c,second.room(),context(c,second,true)).success());
                try(var third=scene(c,nextVitals,nextCarry)){
                    // Clustered spawns are now >8 tiles from entry, outside detection range.
                    // Stand beside a real enemy so this is an AI-defeat fixture, not a safe idle fixture.
                    var enemy=third.enemies().getFirst();
                    third.player().getPosition().setX(enemy.getWorldPosition().x-1);
                    third.player().getPosition().setY(enemy.getWorldPosition().y);
                    assertFalse(third.geometry().collision().isBlocked(RoomPlaySession.hitbox(third.player())));
                    for(int i=0;i<60*60&&third.room().getState()!=RoomState.FAILED;i++)third.tick(1f/60f,Vector2.Zero);
                    assertEquals(RoomState.FAILED,third.room().getState());c.retryChapter();assertEquals("armor_bronze",c.getArmorId());assertEquals(0,c.getGold());assertEquals(0,c.getSoulsEarnedInChapter());assertFalse(c.isShopUnlocked());assertEquals(20,c.getProfileSnapshot().soulBalance);
                }
                var restored=new CampaignSession(saves.load().data().profile);restored.restoreFromCheckpoint(saves.load().data().checkpoint);
                try(var next=scene(restored,null,null)){assertEquals(125,next.player().getVitals().getHp());assertEquals(20,restored.getProfileSnapshot().soulBalance);assertEquals(0,restored.getGold());assertEquals("armor_bronze",restored.getArmorId());assertEquals(2,restored.getHpPotions());}
            }
        }
    }

    @Test void acceptedBossAndPlayerHitsInTheSameTickAlwaysFailWithoutBossRewardOrStory() throws Exception {
        for(float incoming:new float[]{.099f,.1f}){
            var c=new CampaignSession(new ProfileDto());var cp=c.startNewCampaign("fighter","chapter_1","c1_r1","sword_bronze",MetaStats.fullVitals("fighter",new ProfileDto()));var saves=new SaveRepository(directory.resolve("tie"+incoming));assertTrue(saves.saveCheckpoint(c.getProfileSnapshot(),cp).success());
            for(int i=0;i<3;i++){var def=RoomCatalog.room(c.getCurrentRoomId());c.advanceToDestination(new TransitionContext(c.getCampaignId(),def.id(),def.chapterId(),def.nextRoomId(),def.chapterId(),false),null);}
            try(var room=scene(c,null,null)){
                room.tick(.8f,Vector2.Zero);var boss=room.enemies().getFirst();room.player().getPosition().setX(boss.getPosition().getX()-1);room.player().getPosition().setY(boss.getPosition().getY());
                room.player().getVitals().setInitialHp(1,120);boss.getVitals().setInitialHp(1,boss.getMaxHp()); // Setup for simultaneous lethal hits; damage still uses the shared queue.
                assertEquals(ActionResult.SUCCESS,room.combat().requestBasicAttack(boss.getId()));room.combat().queueDamage(DamageEvent.fixed(boss.getId(),1,999_999,16,0,1,DamageType.PHYSICAL,incoming));room.tick(.1f,Vector2.Zero);
                assertEquals(0,room.player().getVitals().getHp());assertFalse(boss.isAlive());assertEquals(RoomState.FAILED,room.room().getState());assertEquals(0,c.getGold());assertEquals(0,c.getSoulsEarnedInChapter());assertTrue(c.getProfileSnapshot().unlockedStoryIds.isEmpty());assertNull(room.portals().getActivePortalHandle());assertTrue(room.room().drainRewardEvents().isEmpty());assertEquals("c1_r1",saves.load().data().checkpoint.entryRoomId);assertFalse(saves.load().data().profile.completedGame);
            }
        }
    }

}
