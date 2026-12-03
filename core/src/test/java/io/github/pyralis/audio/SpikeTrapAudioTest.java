package io.github.pyralis.audio;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.nio.file.Files;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpikeTrapAudioTest {
    @Test void bridgePlaysMetalCueOncePerRoomCycleAndHonorsPauseClearAndDispose() throws Exception {
        var catalog = new AudioCatalog(Files.readString(GameAssetDirectory.locate().resolve("data/audio.json")));
        var played = new ArrayList<String>();
        var out = new AudioOutput() {
            public long play(String cue,float gain) { played.add(cue); return played.size(); }
            public void stop(String cue,long voice) {}
            public void volume(String cue,long voice,float gain) {}
            public void music(float gain,boolean playing) {}
            public String status() { return ""; }
            public void close() {}
        };
        double[] clock={0};
        try(var audio=new AudioService(catalog,out,catalog.defaults(),()->clock[0])) {
            audio.setCombatBlocked(false);
            var campaign=new CampaignSession(new ProfileDto());
            campaign.startNewCampaign("fighter","chapter_2","c2_r2","sword_bronze",new VitalsDto(120,40,100));
            var t=RoomTemplates.byId("normal-four-bars");
            var walls=new boolean[t.width()][t.height()];t.walls().forEach(c->walls[c.x()][c.y()]=true);
            var spawns=new HashMap<String,WorldPoint>();
            for(int i=0;i<t.enemies().size();i++)spawns.put("enemy-0"+(i+1),t.enemies().get(i));
            try(var s=new RoomPlaySession(campaign,RoomCatalog.room("c2_r2"),new RoomGeometry(
                    new GridCollisionWorld(t.width(),t.height(),walls),t.player(),spawns,t.portal()),null)) {
                s.tick(.8f,Vector2.Zero);
                var bridge=new RoomAudioBridge(s,audio);
                bridge.hazardWarning("spike",1); bridge.hazardWarning("spike",1);
                bridge.hazardActive("spike",1); bridge.hazardActive("spike",1);
                assertEquals(List.of("boss-warning","spike-activate"),played);
                clock[0]=1; bridge.hazardActive("spike",1);
                assertEquals(2,played.size());
                audio.setCombatBlocked(true); bridge.hazardActive("spike",2);
                audio.setCombatBlocked(false); bridge.hazardActive("spike",2);
                assertEquals(2,played.size()); // Paused event is dropped, not replayed.
                bridge.hazardActive("spike",3); assertEquals(3,played.size());
                s.enemies().forEach(e->e.receiveDamage(new DamageResult(9999)));s.tick(0,Vector2.Zero);
                clock[0]=2;bridge.hazardActive("spike",4);assertEquals(3,played.size());
                s.close();bridge.hazardActive("spike",5);assertEquals(3,played.size());
            }
        }
    }
}
