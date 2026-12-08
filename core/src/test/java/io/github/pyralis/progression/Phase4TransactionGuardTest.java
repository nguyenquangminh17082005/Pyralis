package io.github.pyralis.progression;

import static org.junit.jupiter.api.Assertions.*;
import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.persistence.*;
import io.github.pyralis.persistence.SaveDtos.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Phase4TransactionGuardTest {
    @TempDir Path path;
    private CampaignSession campaign(String chapter,String room){var c=new CampaignSession(new ProfileDto());c.startNewCampaign("mage",chapter,room,"staff_bronze",MetaStats.fullVitals("mage",new ProfileDto()));return c;}
    private RoomSession clear(CampaignSession c){var r=new RoomSession(RoomCatalog.room(c.getCurrentRoomId()));var ids=java.util.stream.LongStream.range(10,10+r.getDefinition().enemies().size()).boxed().toList();r.completeSpawn(ids);r.updateLoadingCountdown(.8f);ids.forEach(id->r.onEnemyDied(r.getRoomInstanceId(),id));r.finishCombatTick(true,c);return r;}
    private TransitionContext context(CampaignSession c,RoomSession r){var d=r.getDefinition();return new TransitionContext(c.getCampaignId(),d.id(),d.chapterId(),d.nextRoomId(),d.nextChapterId()==null?d.chapterId():d.nextChapterId(),false);}
    @Test void replacingTheDiskCampaignInvalidatesAnOldSameChapterTransition(){
        var saves=new SaveRepository(path);var old=campaign("chapter_1","c1_r1");var source=clear(old);var newer=campaign("chapter_1","c1_r1");assertTrue(saves.saveCheckpoint(newer.getProfileSnapshot(),newer.getCheckpointSnapshot()).success());
        assertFalse(new CampaignTransactions(saves).advance(old,source,context(old,source)).success());
        assertEquals("c1_r1",old.getCurrentRoomId());assertEquals(RoomState.PORTAL_READY,source.getState());assertEquals(newer.getCampaignId(),saves.load().data().checkpoint.campaignId);
    }
    @Test void aFinalBossRoomCannotCompleteAnotherCampaignOrAnEarlierRoom(){
        var saves=new SaveRepository(path);var current=campaign("chapter_3","c3_r1");assertTrue(saves.saveCheckpoint(current.getProfileSnapshot(),current.getCheckpointSnapshot()).success());
        var other=campaign("chapter_3","c3_r1");for(int i=0;i<3;i++){var source=clear(other);other.advanceToDestination(context(other,source),null);}var finalBoss=clear(other);
        assertEquals(RoomState.STORY,finalBoss.getState());assertFalse(new CampaignTransactions(saves).finishVictory(current,finalBoss).success());
        assertFalse(saves.load().data().profile.completedGame);assertNotNull(saves.load().data().checkpoint);
    }
    @Test void aRoomRewardCannotBeCreditedToAnotherCampaignWithTheSameRoomId(){
        var owner=campaign("chapter_1","c1_r1");var wrong=campaign("chapter_1","c1_r1");var r=new RoomSession(RoomCatalog.room("c1_r1"));var ids=java.util.stream.LongStream.range(10,10+r.getDefinition().enemies().size()).boxed().toList();r.completeSpawn(ids);r.updateLoadingCountdown(.8f);
        r.finishCombatTick(true,owner);r.onEnemyDied(r.getRoomInstanceId(),10);r.finishCombatTick(true,wrong);
        assertEquals(0,wrong.getGold());assertEquals(0,wrong.getSoulsEarnedInChapter());r.finishCombatTick(true,owner);assertEquals(8,owner.getGold());
    }
    @Test void nullOrStaleTransitionRequestsReturnFailureWithoutChangingTheSource(){
        var saves=new SaveRepository(path);var c=campaign("chapter_1","c1_r1");assertTrue(saves.saveCheckpoint(c.getProfileSnapshot(),c.getCheckpointSnapshot()).success());var source=clear(c);
        assertFalse(new CampaignTransactions(saves).advance(c,source,null).success());assertEquals(RoomState.PORTAL_READY,source.getState());
    }
    @Test void sameCampaignCannotReuseItsOldFinalRoomAfterReturningToTheEntryCheckpoint(){
        var saves=new SaveRepository(path);var c=campaign("chapter_3","c3_r1");assertTrue(saves.saveCheckpoint(c.getProfileSnapshot(),c.getCheckpointSnapshot()).success());
        for(int i=0;i<3;i++){var source=clear(c);c.advanceToDestination(context(c,source),null);}var finalBoss=clear(c);c.retryChapter();
        assertFalse(new CampaignTransactions(saves).finishVictory(c,finalBoss).success());assertFalse(saves.load().data().profile.completedGame);assertEquals("c3_r1",c.getCurrentRoomId());
    }

}
