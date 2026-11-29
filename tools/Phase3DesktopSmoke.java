import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.*;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.audio.*;
import io.github.pyralis.combat.*;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Real AI/hits/projectiles. Entering a room, actor positions and half-HP are explicit fixtures. */
public final class Phase3DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game=new PyralisGame();
    private final List<CombatAudioEvent> events=new ArrayList<>();
    private int frame;private Throwable failure;private RoomPlaySession previous;
    private List<EnemyStateView> frozen;private List<RoomProjectiles.View> frozenShots;private float frozenTime;
    private float bossStartX;
    public static void main(String[] args){
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated profile required");
        var config=new Lwjgl3ApplicationConfiguration();config.setWindowedMode(1280,720);config.setInitialVisible(false);config.disableAudio(false);
        config.useVsync(false);config.setForegroundFPS(60);new Lwjgl3Application(new Phase3DesktopSmoke(),config);
    }
    @Override public void create(){
        try{var catalog=new AudioCatalog(Files.readString(Path.of(System.getProperty("pyralis.assets"),"data/audio.json")));
            new SettingsRepository(Path.of(System.getProperty("pyralis.saveDir")),catalog.defaults()).save(new AudioSettings(.12f,.4f,.1f));
        }catch(Exception e){throw new IllegalStateException(e);}game.create();
    }
    @Override public void resize(int w,int h){game.resize(w,h);}
    private GameScreen screen(){return (GameScreen)game.getScreen();}
    private RoomPlaySession session(){return screen().session();}
    private EnemyCombatEntity boss(){return session().enemies().getFirst();}
    private void attach(){events.clear();var screen=screen();session().combat().setAudioEventListener(event->{events.add(event);screen.acceptCombatAudio(event);});}
    private void prepare(float x,float y){attach();session().player().getPosition().setX(x);session().player().getPosition().setY(y);session().tick(.8f,Vector2.Zero);session().player().getBaseStats().setCritRate(0);screen().render(0);}
    private void open(String kind,int chapter,int room){
        previous=game.getScreen() instanceof GameScreen?session():null;
        var campaign=new CampaignSession(game.loadSaveData().profile);var stats=PlayableCharacterFactory.baseStats(kind);
        var cp=campaign.startNewCampaign(kind,"chapter_"+chapter,"c"+chapter+"_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));
        var saved=game.saves().saveCheckpoint(campaign.getProfileSnapshot(),cp);check(saved.success(),"Fixture save: "+saved.messageVi());
        for(int index=1;index<room;index++) {
            var definition=RoomCatalog.room(campaign.getCurrentRoomId());
            campaign.advanceToDestination(new TransitionContext(campaign.getCampaignId(),definition.id(),definition.chapterId(),definition.nextRoomId(),definition.chapterId(),false),null);
        }
        game.openRoom(campaign,null);
    }
    private void key(int key){var input=Gdx.input.getInputProcessor();input.keyDown(key);input.keyUp(key);}
    private void clickEnemy(boolean up){var enemy=session().enemies().getFirst();var p=screen().camera().viewport().project(enemy.getWorldPosition());int x=Math.round(p.x),y=Gdx.graphics.getHeight()-Math.round(p.y);Gdx.input.setCursorPosition(x,y);var input=Gdx.input.getInputProcessor();input.touchDown(x,y,0,Input.Buttons.LEFT);if(up)input.touchUp(x,y,0,Input.Buttons.LEFT);}
    private boolean phase2(){return session().combat().enemyStates().stream().anyMatch(EnemyStateView::phase2);}
    private void halfHp(){boss().receiveDamage(new DamageResult(boss().getMaxHp()/2));}
    private long sound(CombatAudioEvent.Kind kind){return events.stream().filter(e->e.kind()==kind).count();}
    @Override public void render(){
        if(failure!=null)return;
        try{
            if(game.getScreen() instanceof GameScreen s){game.audio().update();s.render(1f/60f);}else game.render();
            switch(++frame){
                case 5 -> {check(game.audio().loadedSounds()==20,"Audio asset lifetime");game.startNewCampaign("fighter");}
                case 10 -> prepare(10.5f,10.5f);
                case 14 -> clickEnemy(false);
                case 20 -> {check(session().combat().enemyStates().stream().anyMatch(e->e.telegraph()!=null),"Mob telegraph");capture("phase3-soldier-warning");}
                case 46 -> {check(boss().getHp()==27,"Held mouse repeated/player windup missed");check(session().player().getVitals().getHp()<120,"Mob did not deal real damage");Gdx.input.getInputProcessor().touchUp(0,0,0,Input.Buttons.LEFT);key(Input.Keys.Q);}
                case 49 -> clickEnemy(true);
                case 55 -> {check(!boss().isAlive(),"Real slash did not kill mob");check(session().campaign().getGold()==8&&session().campaign().getSoulsEarnedInChapter()==1,"Death reward");capture("phase3-real-mob-kill");}
                case 60 -> {key(Input.Keys.ESCAPE);frozen=session().combat().enemyStates();frozenShots=session().combat().projectiles();frozenTime=session().simulationTime();screen().render(10);}
                case 64 -> {check(frozen.equals(session().combat().enemyStates())&&frozenShots.equals(session().combat().projectiles())&&frozenTime==session().simulationTime(),"AI/projectile pause freeze");capture("phase3-paused-ai");key(Input.Keys.ESCAPE);}
                case 70 -> open("mage",2,1);
                case 80 -> {check(previous.combat().enemyStates().isEmpty(),"Old controllers retained");prepare(12.5f,7.5f);}
                case 90 -> capture("phase3-mixed-mob-warning");
                case 130 -> {check(session().combat().projectiles().stream().anyMatch(p->p.team()==Team.ENEMY&&p.type()==DamageType.MAGICAL),"Acolyte spell not spawned");capture("phase3-acolyte-projectile");}
                case 172 -> {check(session().player().getVitals().getHp()<85,"Mixed mobs did not deal damage");check(sound(CombatAudioEvent.Kind.ENEMY_SHOT)>0,"Accepted enemy-shot audio");capture("phase3-mixed-combat");}
                case 180 -> open("fighter",1,4);
                case 190 -> {prepare(17,12.5f);bossStartX=boss().getPosition().getX();}
                case 200 -> {check(session().combat().enemyStates().getFirst().telegraph()!=null,"Warden warning");capture("phase3-warden-cone-warning");}
                case 240 -> {check(session().player().getVitals().getHp()==106,"Warden fixed raw16");halfHp();}
                case 245 -> {check(phase2(),"Warden phase2");capture("phase3-warden-phase2");}
                case 310 -> capture("phase3-warden-dash");
                case 345 -> {check(boss().getPosition().getX()<bossStartX-4.9f,"Warden did not dash5");check(session().player().getVitals().getHp()<=89,"Warden raw20 dash");}
                case 360 -> open("mage",2,4);
                case 370 -> prepare(14.5f,12.5f);
                case 420 -> {check(session().combat().projectiles().size()>=3,"Priest fan3");capture("phase3-priest-fan");}
                case 460 -> halfHp();
                case 515 -> {check(phase2(),"Priest phase2");check(sound(CombatAudioEvent.Kind.ENEMY_SHOT)>=2,"Priest ring volley");capture("phase3-priest-ring");}
                case 560 -> {check(session().player().getVitals().getHp()<85,"Priest projectiles did no damage");check(sound(CombatAudioEvent.Kind.BOSS_WARNING)>=2,"Boss warning event");}
                case 580 -> open("fighter",3,4);
                case 590 -> {prepare(14.5f,12.5f);bossStartX=boss().getPosition().getX();}
                case 640 -> {check(session().combat().projectiles().size()>=4,"OldKing fan5");capture("phase3-king-fan");}
                case 645 -> halfHp();
                case 725 -> capture("phase3-king-dash");
                case 825 -> {check(phase2(),"OldKing phase2");check(boss().getPosition().getX()<bossStartX-4.9f,"OldKing dash");check(sound(CombatAudioEvent.Kind.ENEMY_SHOT)>=2,"OldKing ring");capture("phase3-king-ring");}
                case 830 -> Gdx.graphics.setWindowedMode(1000,800);
                case 835 -> {capture("phase3-boss-resize");clickEnemy(true);}
                case 843 -> check(screen().selectedTargetId()!=null&&screen().selectedTargetId()==boss().getId(),"Resized boss target selection");
                case 850 -> {check(session().player().getVitals().getHp()<120,"OldKing no real damage");check(game.audio().loadedSounds()==20,"Audio reloaded across rooms");System.out.println("PHASE3_NATIVE_PASS: real AI mob hits/death/reward, mixed mobs, freeze/unload, all boss patterns/phase2/telegraphs, pooled enemy shots and actual accepted audio. Room entry/positions/half-HP use explicit fixtures; not campaign completion proof.");Gdx.app.exit();}
            }
        }catch(Throwable e){failure=e;e.printStackTrace();Gdx.app.exit();}
    }
    private static void capture(String name){var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());try{PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"),name+".png").toString()),pixels,6,true);}finally{pixels.dispose();}}
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    @Override public void dispose(){game.dispose();if(failure!=null)throw new IllegalStateException("Phase3 smoke failed",failure);}
}
