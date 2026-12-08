import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.model.*;
import io.github.pyralis.combat.*;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;

/** Test fixtures for presentation only; benchmark uses default stats, normal AI and one 60Hz tick/frame. */
public final class Phase5DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private Throwable failure;
    private int frame, scenario=-1, sampleFrame, lifecycle;
    private CampaignPilot pilot;
    private long lastFrame;
    private final List<Double> work = new ArrayList<>(), intervals = new ArrayList<>();
    private final List<String> report = new ArrayList<>(List.of("scenario,width,height,samples,meanWorkMs,p95WorkMs,p99WorkMs,meanFrameMs,p95FrameMs,observedFps,peakJavaHeapMiB"));
    private float frozen;
    private boolean executing, sceneRequested;
    private long heapPeak;
    private final String[] names={"fighter-seven-mobs","mage-seven-mobs","mage-old-king","mage-1080p"};
    public static void main(String[] args) {
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated profile required");
        var c = new Lwjgl3ApplicationConfiguration(); c.setTitle("Pyralis — Phase 5 local check");
        c.setWindowedMode(1280,720); c.setInitialVisible(true); c.disableAudio(false); c.useVsync(false); c.setForegroundFPS(60);
        new Lwjgl3Application(new Phase5DesktopSmoke(),c);
    }
    @Override public void create() {
        try {
            var catalog = new io.github.pyralis.audio.AudioCatalog(Files.readString(Path.of(System.getProperty("pyralis.assets"),"data/audio.json")));
            new io.github.pyralis.audio.SettingsRepository(Path.of(System.getProperty("pyralis.saveDir")),catalog.defaults())
                    .save(new io.github.pyralis.audio.AudioSettings(.12f,.4f,.1f));
            game.create();
            Files.writeString(out("graphics.txt"),"OS="+System.getProperty("os.name")+" "+System.getProperty("os.arch")+"\nJava="+System.getProperty("java.version")
                    +"\nGL_VENDOR="+Gdx.gl.glGetString(GL20.GL_VENDOR)+"\nGL_RENDERER="+Gdx.gl.glGetString(GL20.GL_RENDERER)
                    +"\nGL_VERSION="+Gdx.gl.glGetString(GL20.GL_VERSION)+"\nvisible window; vsync off; foreground cap 60; audio on; normal 60Hz simulation; 120 warm-up + 360 sampled frames per scene\n");
        } catch(Exception e) {throw new IllegalStateException(e);}
    }
    @Override public void resize(int w,int h) {game.resize(w,h);}
    private GameScreen screen() {return (GameScreen)game.getScreen();}
    private RoomPlaySession session() {return screen().session();}
    private void key(int code) {var p=Gdx.input.getInputProcessor();p.keyDown(code);p.keyUp(code);}
    private void clickEnemy() {
        var enemy=session().enemies().getFirst();var p=screen().camera().viewport().project(enemy.getWorldPosition());
        int x=Math.round(p.x),y=Gdx.graphics.getHeight()-Math.round(p.y); Gdx.input.setCursorPosition(x,y);
        var input=Gdx.input.getInputProcessor();input.touchDown(x,y,0,Input.Buttons.LEFT);input.touchUp(x,y,0,Input.Buttons.LEFT);
    }
    private void prepare(float distance) {
        session().tick(.81f,Vector2.Zero); var enemy=session().enemies().getFirst();
        session().player().getPosition().setX(enemy.getPosition().getX()-distance);
        session().player().getPosition().setY(enemy.getPosition().getY()); screen().render(0);
    }
    private void open(String kind,int chapter,int room) {
        RoomPlaySession old=game.getScreen() instanceof GameScreen?session():null;
        var campaign=new CampaignSession(game.loadSaveData().profile);var stats=PlayableCharacterFactory.baseStats(kind);
        var cp=campaign.startNewCampaign(kind,"chapter_"+chapter,"c"+chapter+"_r1",kind.equals("mage")?"staff_bronze":"sword_bronze",new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));
        check(game.saves().saveCheckpoint(campaign.getProfileSnapshot(),cp).success(),"fixture checkpoint");
        for(int i=1;i<room;i++) {
            var d=RoomCatalog.room(campaign.getCurrentRoomId());
            campaign.advanceToDestination(new TransitionContext(campaign.getCampaignId(),d.id(),d.chapterId(),d.nextRoomId(),d.chapterId(),false),null);
        }
        game.openRoom(campaign,null);
        if(old!=null) Gdx.app.postRunnable(() -> {
            try {
                check(old.combat().poolStats().active()==0&&old.combat().poolStats().obtained()==old.combat().poolStats().returned(),"old projectile pool leaked");
                check(old.combat().visuals().pose()==null&&old.combat().visuals().impacts().isEmpty(),"old effects leaked");
            } catch(Throwable e) {failure=e;e.printStackTrace();Gdx.app.exit();}
        });
    }
    private void startScenario() {
        sampleFrame=0;work.clear();intervals.clear();heapPeak=0;lastFrame=0;
        Gdx.graphics.setWindowedMode(scenario==3?1920:1280,scenario==3?1080:720);
        open(scenario==0?"fighter":"mage",scenario==2?3:2,scenario==2?4:3);
        pilot=null;
    }
    private double percentile(List<Double> values,double fraction) {var sorted=new ArrayList<>(values);Collections.sort(sorted);return sorted.get((int)Math.ceil(sorted.size()*fraction)-1);}
    private void benchmark() throws Exception {
        if(!sceneRequested) {startScenario();sceneRequested=true;return;}
        if(pilot==null) {
            var t=io.github.pyralis.world.RoomTemplates.byId(session().definition().mapPath().replace("maps/","").replace(".tmx",""));
            pilot=new CampaignPilot(new io.github.pyralis.world.CollisionNavigationAdapter(session().geometry().collision(),t.width(),t.height()));
        }
        long start=System.nanoTime();
        if(sampleFrame>=120 && lastFrame!=0) intervals.add((start-lastFrame)/1e6);
        lastFrame=start;
        pilot.step(session(),1f/60f);game.audio().update();screen().render(0);Gdx.gl.glFinish();
        long end=System.nanoTime();
        if(sampleFrame>=120) {
            work.add((end-start)/1e6);
            heapPeak=Math.max(heapPeak,Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory());
        }
        if(++sampleFrame==480) {
            check(session().room().getState()==RoomState.ACTIVE,"benchmark no longer active");
            double mean=work.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
            double interval=intervals.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
            String row=String.format(Locale.ROOT,"%s,%d,%d,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.2f,%.1f",names[scenario],Gdx.graphics.getWidth(),Gdx.graphics.getHeight(),work.size(),mean,percentile(work,.95),percentile(work,.99),interval,percentile(intervals,.95),1000/interval,heapPeak/1048576.0);
            report.add(row);System.out.println("PHASE5_PERF "+row);capture(names[scenario]);
            if(++scenario==4) {Files.write(out("performance.csv"),report);frame=1000;} else {sampleFrame=0;sceneRequested=false;}
        }
    }
    @Override public void render() {
        if(failure!=null||executing)return;
        executing=true;
        try {
            if(scenario>=0&&scenario<4) {benchmark();return;}
            if(frame>=1000&&frame<1040) {
                if(frame%2==0) {open(frame%4==0?"mage":"fighter",1,1);frame++;return;}
                session().tick(.81f,Vector2.Zero);
                session().combat().requestSkill(new io.github.pyralis.world.WorldPoint(15,10));screen().render(0);
                check(game.audio().loadedSounds()==20,"sound reloaded during room lifecycle");lifecycle++;frame++;return;
            }
            if(frame==1040) {open("fighter",1,1);frame++;return;}
            if(frame==1041) {prepare(1);frame++;return;}
            if(frame>1041) {
                // Deliberately stand still: actual AI must produce the defeat and grayscale flow.
                for(int i=0;i<30&&!session().player().getVitals().isDead();i++)session().tick(1f/60f,Vector2.Zero);
                screen().render(1f/60f);
                if(screen().flow().overlay()==GameplayFlow.Overlay.FAILURE&&screen().flow().grayscale()==1) {
                    capture("death-gray-ui-color");check(game.audio().loadedSounds()==20,"sound lifetime");
                    Files.writeString(out("result.txt"),"PHASE5_NATIVE_PASS: player attack/skill assets, live projectile direction/anchor, pause, resize, focus, 20 room reopen/dispose cycles, real AI defeat fade, real audio device, four performance scenes.\n");
                    System.out.println("PHASE5_NATIVE_PASS lifecycle="+lifecycle+" audio="+game.audio().status());Gdx.app.exit();
                }
                if(++frame>1500)throw new IllegalStateException("AI defeat timeout");return;
            }
            game.audio().update();if(game.getScreen() instanceof GameScreen s)s.render(1f/60f);else game.render();
            switch(++frame) {
                case 5 -> game.startNewCampaign("fighter");
                case 10 -> prepare(1);
                case 12 -> clickEnemy();
                case 14 -> {check(session().combat().visuals().pose()!=null,"accepted fighter pose");capture("fighter-slash");}
                case 20 -> {check(!session().combat().visuals().impacts().isEmpty(),"applied hit flash");capture("fighter-hit-flash");key(Input.Keys.Q);}
                case 22 -> clickEnemy();
                case 24 -> {check("skill".equals(session().combat().visuals().pose().animation()),"accepted skill pose");capture("fighter-ash-cleave");key(Input.Keys.ESCAPE);frozen=session().simulationTime();}
                case 25 -> {screen().render(10);check(session().simulationTime()==frozen,"pause advanced combat/visual clock");capture("paused-cleave");key(Input.Keys.ESCAPE);}
                case 50 -> game.startNewCampaign("mage");
                case 60 -> prepare(3);
                case 62 -> clickEnemy();
                case 72 -> {check(!session().combat().projectiles().isEmpty(),"live mage bolt");capture("mage-bolt");}
                case 80 -> key(Input.Keys.Q);
                case 82 -> clickEnemy();
                case 84 -> {check(session().combat().projectiles().stream().anyMatch(RoomProjectiles.View::skill),"live flame");capture("mage-flame");key(Input.Keys.ESCAPE);frozen=session().simulationTime();}
                case 85 -> {screen().render(10);check(session().simulationTime()==frozen,"pause advanced projectile");key(Input.Keys.ESCAPE);}
                case 100 -> Gdx.graphics.setWindowedMode(1000,800);
                case 105 -> {capture("resize-1000x800");game.pause();frozen=session().simulationTime();}
                case 106 -> {screen().render(10);check(session().simulationTime()==frozen&&!game.audio().musicPlaying(),"focus advanced game/audio");game.resume();}
                case 110 -> {check(screen().flow().blocksGameplay(),"focus resumed gameplay without consent");key(Input.Keys.ESCAPE);}
                case 120 -> {scenario=0;sampleFrame=0;}
            }
        } catch(Throwable e) {failure=e;e.printStackTrace();Gdx.app.exit();} finally {executing=false;}
    }
    private static Path out(String name) {return Path.of(System.getProperty("pyralis.smokeOutput"),name);}
    private static void capture(String name) {
        var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        try {PixmapIO.writePNG(Gdx.files.absolute(out(name+".png").toString()),pixels,6,true);}finally {pixels.dispose();}
    }
    private static void check(boolean ok,String message) {if(!ok)throw new IllegalStateException(message);}
    @Override public void dispose() {game.dispose();if(failure!=null)throw new IllegalStateException("Phase5 native failed",failure);}
}
