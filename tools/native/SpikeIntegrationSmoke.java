import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.*;
import io.github.pyralis.model.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.util.*;

/** External diagnostic against unmodified packaged spike-s3-16d0918. Scene placement/clear are explicit fixtures. */
public final class SpikeIntegrationSmoke extends ApplicationAdapter {
    private static final float DT=1f/60;
    private final PyralisGame game=new PyralisGame();
    private final List<String> log=new ArrayList<>();
    private Throwable failure;
    private int frame, stage, wait, loaded, hazardHits, warningPause;
    private float moveStart, frozen;
    private EnemyCombatEntity target;
    private int hpBefore;
    private RoomPlaySession old;
    private boolean warningSeen,activeSeen;
    private static Path out(String name){return Path.of(System.getProperty("review.output"),name);}
    public static void main(String[] args){
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated save required");
        var config=new Lwjgl3ApplicationConfiguration();config.setTitle("Pyralis integration spike-s3-16d0918 review");
        config.setWindowedMode(1280,720);config.setInitialVisible(true);config.disableAudio(false);config.useVsync(false);config.setForegroundFPS(60);
        new Lwjgl3Application(new SpikeIntegrationSmoke(),config);
    }
    private void record(String message){log.add(message);System.out.println(message);}
    private void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private GameScreen screen(){check(game.getScreen() instanceof GameScreen,"GameScreen unavailable: "+game.getScreen().getClass().getName());return (GameScreen)game.getScreen();}
    private RoomPlaySession room(){return screen().session();}
    private void key(int key){Gdx.input.getInputProcessor().keyDown(key);Gdx.input.getInputProcessor().keyUp(key);}
    private Stage ui(){return (Stage)((InputMultiplexer)Gdx.input.getInputProcessor()).getProcessors().first();}
    private TextButton button(Group group,String text){for(Actor actor:group.getChildren()){if(actor instanceof TextButton b&&b.getText().toString().equals(text))return b;if(actor instanceof Group g){var b=button(g,text);if(b!=null)return b;}}return null;}
    private void tap(String text){TextButton b=button(ui().getRoot(),text);check(b!=null,"Missing button "+text);var p=b.localToStageCoordinates(new Vector2(b.getWidth()/2,b.getHeight()/2));ui().stageToScreenCoordinates(p);var input=Gdx.input.getInputProcessor();input.touchDown(Math.round(p.x),Math.round(p.y),0,0);input.touchUp(Math.round(p.x),Math.round(p.y),0,0);}
    private void capture(String name){var p=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());try{PixmapIO.writePNG(Gdx.files.absolute(out(name+".png").toString()),p,6,true);}finally{p.dispose();}}
    @Override public void create(){try{game.create();Files.writeString(out("graphics.txt"),"Java="+System.getProperty("java.version")+"\nGL="+Gdx.gl.glGetString(GL20.GL_RENDERER)+"\nVersion="+Gdx.gl.glGetString(GL20.GL_VERSION)+"\n");}catch(Throwable t){fail(t);}}
    @Override public void resize(int w,int h){game.resize(w,h);}
    private void fixture(String kind,int chapter,int index){
        if(game.getScreen() instanceof GameScreen s)old=s.session();
        var campaign=new CampaignSession(new ProfileDto());var stats=PlayableCharacterFactory.baseStats(kind);
        var cp=campaign.startNewCampaign(kind,"chapter_"+chapter,"c"+chapter+"_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));
        check(game.saves().saveCheckpoint(campaign.getProfileSnapshot(),cp).success(),"fixture save");
        for(int i=1;i<index;i++){var d=RoomCatalog.room(campaign.getCurrentRoomId());campaign.recordClearedNormalRoom(d.id());campaign.advanceToDestination(new TransitionContext(campaign.getCampaignId(),d.id(),d.chapterId(),d.nextRoomId(),d.chapterId(),false),null);}
        game.openRoom(campaign,null);
    }
    private void prepareAttack(float distance){
        room().tick(.81f,Vector2.Zero);target=room().enemies().getFirst();
        room().player().getPosition().setX(target.getWorldPosition().x-distance);room().player().getPosition().setY(target.getWorldPosition().y);
        check(!room().geometry().collision().isBlocked(RoomPlaySession.hitbox(room().player())),"fixture inside wall");
        screen().render(0);hpBefore=target.getHp();check(room().combat().requestBasicAttack(target.getId())==ActionResult.SUCCESS,"basic rejected");
    }
    private void verifyDisposed(){if(old==null)return;check(old.room().getState()==RoomState.DISPOSED,"old room retained");check(old.combat().poolStats().active()==0,"old projectiles retained");check(old.hazardStates().stream().allMatch(v->v.isClosed()),"old hazard retained");old=null;}
    @Override public void render(){
        if(failure!=null)return;
        try{
            if(++frame>2400)throw new IllegalStateException("Native timeout stage="+stage);
            game.audio().update();if(game.getScreen() instanceof GameScreen s)s.render(DT);else game.render();
            switch(stage){
                case 0 -> {if(frame<5)return;capture("menu");record("Menu rendered; actual audio output initialized, sounds="+game.audio().loadedSounds());game.startNewCampaign("fighter");wait=5;stage=1;}
                case 1 -> {if(wait-->0)return;check(room().enemies().size()==7,"new roster missing");prepareAttack(1);wait=18;stage=2;}
                case 2 -> {if(wait-->0)return;check(target.getHp()<hpBefore,"fighter basic did not damage");record("Fighter basic: enemy HP "+hpBefore+" -> "+target.getHp());capture("fighter-basic");check(room().combat().requestSkill(new WorldPoint(target.getWorldPosition().x,target.getWorldPosition().y))==ActionResult.SUCCESS,"fighter skill");moveStart=room().player().getPosition().getX();Gdx.input.getInputProcessor().keyDown(Input.Keys.D);wait=10;stage=3;}
                case 3 -> {if(wait-->0)return;Gdx.input.getInputProcessor().keyUp(Input.Keys.D);check(room().player().getPosition().getX()>moveStart,"WASD movement");check(room().player().getVitals().getMana()<40,"fighter skill mana");capture("fighter-skill");record("Fighter skill/movement rendered");game.startNewCampaign("mage");wait=5;stage=4;}
                case 4 -> {if(wait-->0)return;prepareAttack(3);wait=45;stage=5;}
                case 5 -> {if(wait-->0)return;check(target.getHp()<hpBefore,"mage basic did not damage");record("Mage basic: enemy HP "+hpBefore+" -> "+target.getHp());check(room().combat().requestSkill(new WorldPoint(target.getWorldPosition().x,target.getWorldPosition().y))==ActionResult.SUCCESS,"mage skill");wait=15;stage=6;}
                case 6 -> {if(wait-->0)return;check(room().player().getVitals().getMana()<100,"mage skill mana");capture("mage-skill");key(Input.Keys.ESCAPE);frozen=room().simulationTime();wait=30;stage=7;}
                case 7 -> {if(wait-->0)return;check(room().simulationTime()==frozen,"pause advanced simulation");capture("paused");key(Input.Keys.ESCAPE);record("Pause froze simulation across 30 native frames");fixture("mage",2,2);wait=5;stage=8;}
                case 8 -> {
                    if(wait-->0)return;verifyDisposed();room().tick(.81f,Vector2.Zero);
                    check(room().activeHazards().size()==1,"c2_r2 trap missing");var z=room().activeHazards().getFirst();
                    int i=0;for(var enemy:room().enemies()){enemy.setWorldPosition(25.5f+(i%3),16.5f+(i/3)*.7f);i++;}
                    room().player().getPosition().setX(z.x()+z.width()/2);room().player().getPosition().setY(z.y()+z.height()/2);
                    room().combat().addHitEventListener(hit->{if(hit.attackerId()==io.github.pyralis.controller.HazardCycleController.ENVIRONMENTAL_SOURCE_ID){hazardHits++;record("Environment hit: damage="+hit.finalDamage()+" hp="+hit.currentHp()+" id="+hit.hitId());}});
                    stage=9;
                }
                case 9 -> {
                    var v=room().hazardStates().getFirst();
                    if(v.isWarning()&&!warningSeen){warningSeen=true;capture("hazard-warning");key(Input.Keys.ESCAPE);frozen=room().simulationTime();warningPause=30;stage=10;return;}
                    if(v.isActive()&&!activeSeen){activeSeen=true;capture("hazard-active");}
                    if(activeSeen&&v.phase()==io.github.pyralis.controller.HazardStateView.Phase.RECOVERING){
                        check(hazardHits==1,"Expected one accepted trap hit, got "+hazardHits);record("c2_r2 trap: warning/active rendered; one accepted environmental hit");
                        // Clear fixture only: validates lifecycle/UI, not player combat clear or balance.
                        room().enemies().forEach(e->e.receiveDamage(new DamageResult(99999)));room().tick(DT,Vector2.Zero);
                        check(room().room().getState()==RoomState.PORTAL_READY,"clear fixture did not open portal");check(room().hazardStates().stream().allMatch(s->s.isClosed()),"clear did not close hazards");
                        var p=room().geometry().portalSpawn();room().player().getPosition().setX(p.x());room().player().getPosition().setY(p.y());screen().render(0);key(Input.Keys.E);wait=3;stage=11;
                    }
                }
                case 10 -> {if(warningPause-->0)return;check(room().simulationTime()==frozen,"warning timer ran during pause");key(Input.Keys.ESCAPE);stage=9;}
                case 11 -> {if(wait-->0)return;check(screen().flow().overlay()==GameplayFlow.Overlay.PORTAL,"portal input");tap("Cửa hàng");wait=3;stage=12;}
                case 12 -> {if(wait-->0)return;check(screen().flow().overlay()==GameplayFlow.Overlay.SHOP,"shop missing");check(ui().getRoot().findActor("shop-view")!=null,"shop UI missing");capture("shop");record("Clear fixture: hazards closed, portal and shop UI opened");fixture("fighter",1,1);wait=5;stage=13;}
                case 13 -> {if(wait-->0)return;verifyDisposed();room().tick(.81f,Vector2.Zero);target=room().enemies().getFirst();room().player().getPosition().setX(target.getWorldPosition().x-.8f);room().player().getPosition().setY(target.getWorldPosition().y);wait=0;stage=14;}
                case 14 -> {
                    for(int i=0;i<30&&!room().player().getVitals().isDead();i++)room().tick(DT,Vector2.Zero);
                    if(screen().flow().overlay()==GameplayFlow.Overlay.FAILURE&&screen().flow().grayscale()>=1){capture("actual-ai-defeat");old=room();tap("Thử lại chương");wait=5;stage=15;}
                }
                case 15 -> {if(wait-->0)return;verifyDisposed();check(room().definition().id().equals("c1_r1"),"Retry checkpoint");check(room().player().getVitals().getHp()==room().player().getBaseStats().getMaxHp(),"Retry HP");capture("retry");record("Actual AI defeat, grayscale failure UI and Retry chapter succeeded");loaded=0;stage=16;wait=0;}
                case 16 -> {if(loaded==24){record("Loaded/rendered all 24 class-room fixtures; disposed old rooms/pools/hazards");check(game.audio().loadedSounds()==21,"audio reloaded");record("INTEGRATION_NATIVE_PASS spike-s3-16d0918; fixtures are not campaign/balance acceptance");Files.write(out("native-result.txt"),log);Gdx.app.exit();return;}fixture(loaded<12?"fighter":"mage",loaded%12/4+1,loaded%4+1);wait=3;stage=17;}
                case 17 -> {if(wait-->0)return;verifyDisposed();int expected=room().definition().enemies().size();check(room().enemies().size()==expected,"spawn count mismatch");if(room().definition().type()==RoomType.BOSS)check(room().activeHazards().isEmpty(),"boss hazard active");if(loaded==22)capture("mage-nine-mobs");record("Fixture "+room().campaign().getCharacterId()+" "+room().definition().id()+" loaded enemies="+expected);loaded++;stage=16;}
            }
        }catch(Throwable t){fail(t);}
    }
    private void fail(Throwable t){failure=t;t.printStackTrace();try{log.add("FAILED "+t);Files.write(out("native-result.txt"),log);}catch(Exception ignored){}Gdx.app.exit();}
    @Override public void dispose(){game.dispose();if(failure!=null)throw new IllegalStateException("Native check failed",failure);}
}
