import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.*;
import io.github.pyralis.controller.*;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.util.*;

/** Packaged native game, real map/audio/render; actor positioning is an explicit fixture. */
public final class SpikeNativeSmoke extends ApplicationAdapter {
    static final float DT=1f/60;
    final PyralisGame game=new PyralisGame();
    final List<String> log=new ArrayList<>();
    int kind,frames,hits,pauseFrames,clipFrame, hp,steps;
    float previousX,previousY;
    List<HazardStateView> frozen;
    HazardStateView.Phase prior;
    final Set<HazardStateView.Phase> paused=EnumSet.noneOf(HazardStateView.Phase.class);
    HazardZone locked;
    boolean dashed,failed,preparing,started,rendering;
    RoomPlaySession oldRoom;
    String name(){return kind==0?"fighter":"mage";}
    Path out(String name){return Path.of(System.getProperty("review.output"),name);}
    GameScreen screen(){return (GameScreen)game.getScreen();}
    RoomPlaySession room(){return screen().session();}
    void check(boolean ok,String message){if(!ok)throw new IllegalStateException(name()+": "+message);}
    void record(String message){log.add(message);System.out.println(message);}
    void escape(){var input=Gdx.input.getInputProcessor();input.keyDown(Input.Keys.ESCAPE);input.keyUp(Input.Keys.ESCAPE);}
    void capture(String file){var p=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());try{PixmapIO.writePNG(Gdx.files.absolute(out(file+".png").toString()),p,6,true);}finally{p.dispose();}}
    public static void main(String[] args){
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Separate save required");
        var c=new Lwjgl3ApplicationConfiguration();c.setTitle("Pyralis spike trap S4 verification");
        c.setWindowedMode(1280,720);c.setInitialVisible(true);c.setForegroundFPS(60);c.useVsync(false);
        new Lwjgl3Application(new SpikeNativeSmoke(),c);
    }
    void fixture(){
        var c=new CampaignSession(new ProfileDto());var stats=PlayableCharacterFactory.baseStats(name());
        c.startNewCampaign(name(),"chapter_2","c2_r1",kind==0?"sword_bronze":"staff_bronze",
                new VitalsDto(stats.getMaxHp(),stats.getMaxMana(),stats.getMaxSta()));
        c.recordClearedNormalRoom("c2_r1");
        c.advanceToDestination(new TransitionContext(c.getCampaignId(),"c2_r1","chapter_2","c2_r2","chapter_2",false),null);
        game.openRoom(c,null);
        preparing=true;
    }
    void prepareActors(){
        if(oldRoom!=null){check(oldRoom.room().getState()==RoomState.DISPOSED,"old room not disposed");oldRoom=null;}
        // Park real AI outside aggro range. Do not disable AI, modify stats or grant health.
        for(var e:room().enemies())e.setWorldPosition(2.5f,17.5f);
        room().player().getPosition().setX(8.5f);room().player().getPosition().setY(5.5f);
        room().combat().addHitEventListener(hit->{
            if(hit.attackerId()==HazardCycleController.ENVIRONMENTAL_SOURCE_ID){hits++;record(name()+" accepted trap damage="+hit.finalDamage());}
        });
        hits=0;prior=null;steps=0;paused.clear();dashed=false;locked=null;clipFrame=0;
        var z=room().hazardStates().getFirst().zone();previousX=z.x();previousY=z.y();hp=room().player().getVitals().getHp();
    }
    @Override public void create(){try{game.create();}catch(Throwable t){fail(t);}}
    @Override public void resize(int w,int h){game.resize(w,h);}
    @Override public void render(){if(failed||rendering)return;rendering=true;try{
        if(++frames>2400)throw new IllegalStateException("timeout");
        if(frames<5){game.render();return;}
        if(!started){started=true;fixture();return;}
        if(preparing && (!(game.getScreen() instanceof GameScreen)
                || !room().campaign().getCharacterId().equals(name()))){game.render();return;}
        if(preparing){prepareActors();preparing=false;}
        game.audio().update();
        if(pauseFrames>0){
            room().tick(DT,Vector2.X);screen().render(0);
            check(frozen.equals(room().hazardStates()),"pause changed snapshot");
            if(--pauseFrames==0){escape();record(name()+" pause held "+prior);}
            return;
        }
        var v=room().hazardStates().getFirst();
        if(v.phase()!=prior && room().room().getState()==RoomState.ACTIVE){
            prior=v.phase();
            if(v.isWarning()){
                locked=v.zone();room().player().getPosition().setX(locked.x()+2);room().player().getPosition().setY(locked.y()+2);
                check(!room().geometry().collision().isBlocked(RoomPlaySession.hitbox(room().player())),"center in wall");
            }
            screen().render(0);capture(name()+"-"+v.cycleNumber()+"-"+prior);
            if(v.cycleNumber()<=1 && paused.add(prior)){
                escape();frozen=room().hazardStates();pauseFrames=15;return;
            }
        }
        if(v.cycleNumber()==3 && v.isWarning() && v.remainingSeconds()<.04f && !dashed){
            check(room().combat().requestDash(Vector2.X)==ActionResult.SUCCESS,"dash rejected");dashed=true;
        }
        Vector2 move=v.cycleNumber()==1&&v.isWarning()?Vector2.X:Vector2.Zero;
        room().tick(DT,move);steps++;
        var after=room().hazardStates().getFirst();
        if(v.isWarning()||v.isActive())check(v.zone().equals(after.zone()),"moved after warning");
        if(v.phase()==HazardStateView.Phase.WAITING){
            double distance=Math.hypot(after.zone().x()-previousX,after.zone().y()-previousY);
            check(distance<=DT+.0001,"speed exceeds one tile/s");
        }
        previousX=after.zone().x();previousY=after.zone().y();
        check(!room().geometry().collision().isBlocked(after.zone().bounds()),"trap footprint intersects wall");
        if(after.isActive()&&after.cycleNumber()==1){
            check(!RoomPlaySession.hitbox(room().player()).overlaps(locked.bounds()),"walking failed to escape full hitbox");
            check(hits==0,"walking took trap damage");
        }
        screen().render(0);
        if(steps%6==0 && after.cycleNumber()<=2)capture(String.format("clip-%s-%03d",name(),clipFrame++));
        if(after.cycleNumber()==3 && after.phase()==HazardStateView.Phase.RECOVERING){
            check(dashed,"dash scenario did not execute");check(hits==1,"expected only standing cycle hit, got "+hits);
            check(room().player().getVitals().getHp()==hp-(kind==0?13:12),"unexpected damage / AI interference");
            check(paused.size()==4,"not all phases paused");check(game.audio().loadedSounds()==21,"sound reload/count");
            Gdx.graphics.setWindowedMode(960,540);screen().render(0);capture(name()+"-resized");
            record(name()+" PASS: two recorded cycles, walk escape, standing hit, dash iframe, four phase pauses, resize");
            var old=room();
            if(kind++==0){oldRoom=old;Gdx.graphics.setWindowedMode(1280,720);fixture();}
            else{record("SPIKE_NATIVE_PASS; placement fixtures, not campaign or human balance acceptance");Files.write(out("spike-result.txt"),log);Gdx.app.exit();}
        }
    }catch(Throwable t){fail(t);}finally{rendering=false;}}
    void fail(Throwable t){failed=true;t.printStackTrace();try{Files.writeString(out("spike-result.txt"),"FAILED "+t);}catch(Exception ignored){}Gdx.app.exit();}
    @Override public void dispose(){game.dispose();if(failed)throw new IllegalStateException("Spike native failed");}
}
