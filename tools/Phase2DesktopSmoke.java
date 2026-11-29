import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.*;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.world.WorldPoint;
import java.nio.file.Path;

/** Isolated survival fixture: normal-mob attack power is zeroed below, AI movement stays active.
 * Full enemy damage/telegraphs are verified by Phase3DesktopSmoke. */
public final class Phase2DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game=new PyralisGame();
    private int frame;private Throwable failure;
    private float dashStartX,frozenX,frozenTime;
    private CombatCarryover frozen,carry;
    private io.github.pyralis.persistence.SaveDtos.VitalsDto vitals;
    public static void main(String[] args){
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated save required");
        var config=new Lwjgl3ApplicationConfiguration();config.setWindowedMode(1280,720);config.setInitialVisible(false);
        config.disableAudio(true);config.useVsync(false);config.setForegroundFPS(60);new Lwjgl3Application(new Phase2DesktopSmoke(),config);
    }
    @Override public void create(){game.create();}
    @Override public void resize(int w,int h){game.resize(w,h);}
    private GameScreen screen(){return (GameScreen)game.getScreen();}
    private RoomPlaySession session(){return screen().session();}
    private void key(int code){var input=Gdx.input.getInputProcessor();input.keyDown(code);input.keyUp(code);}
    private void click(float x,float y){var p=screen().camera().viewport().project(new Vector2(x,y));int sx=Math.round(p.x),sy=Gdx.graphics.getHeight()-Math.round(p.y);Gdx.input.setCursorPosition(sx,sy);var input=Gdx.input.getInputProcessor();input.touchDown(sx,sy,0,Input.Buttons.LEFT);input.touchUp(sx,sy,0,Input.Buttons.LEFT);}
    private void enemyClick(){var enemy=session().enemies().getFirst();click(enemy.getPosition().getX(),enemy.getPosition().getY());}
    private void hit(long id,DamageType type){session().combat().queueDamage(DamageEvent.fixed(session().enemies().getFirst().getId(),1,1_000_000+id,18,0,1,type,session().simulationTime()));}
    private Stage stage(){return (Stage)((InputMultiplexer)Gdx.input.getInputProcessor()).getProcessors().first();}
    private TextButton find(Group group,String label){for(var actor:group.getChildren()){if(actor instanceof TextButton b && b.getText().toString().equals(label))return b;if(actor instanceof Group g){var b=find(g,label);if(b!=null)return b;}}return null;}
    private void tap(String label){var b=find(stage().getRoot(),label);check(b!=null&&!b.isDisabled(),"Missing button "+label);var p=stage().stageToScreenCoordinates(b.localToStageCoordinates(new Vector2(b.getWidth()/2,b.getHeight()/2)));var input=Gdx.input.getInputProcessor();input.touchDown(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);input.touchUp(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);}
    @Override public void render(){
        if(failure!=null)return;
        try{
            if(game.getScreen() instanceof GameScreen s){
                s.session().enemies().stream().filter(e->e.getRole()==io.github.pyralis.model.EnemyRole.NORMAL_MOB)
                        .forEach(e->e.getBaseStats().setBaseAttack(0));
                game.audio().update();s.render(1f/60f);
            }else game.render();
            switch(++frame){
                case 5 -> game.startNewCampaign("fighter");
                case 10 -> {session().tick(.8f,Vector2.Zero);session().player().getPosition().setX(10.5f);session().player().getPosition().setY(10.5f);session().player().getVitals().setInitialHp(60,120);session().player().getVitals().setInitialMana(10,40);screen().render(0);key(Input.Keys.Q);}
                case 13 -> {check(screen().skillPreview()!=null,"Aim before dash");dashStartX=session().player().getPosition().getX();Gdx.input.getInputProcessor().keyDown(Input.Keys.D);key(Input.Keys.SPACE);key(Input.Keys.NUM_1);}
                case 15 -> {check(session().combat().isDashing(),"Space did not dash");check(screen().skillPreview()==null,"Dash retained aim");check(session().campaign().getHpPotions()==2,"Potion used during dash");hit(1,DamageType.PHYSICAL);key(Input.Keys.Q);capture("phase2-dash");}
                case 18 -> {check(session().player().getVitals().getHp()==60,"Early dash was vulnerable");key(Input.Keys.ESCAPE);frozen=session().combat().snapshot();frozenTime=session().simulationTime();frozenX=session().player().getPosition().getX();screen().render(10);}
                case 22 -> {check(frozen.equals(session().combat().snapshot()),"Pause changed combat timers");check(frozenTime==session().simulationTime()&&frozenX==session().player().getPosition().getX(),"Pause moved dash");capture("phase2-pause-dash");key(Input.Keys.ESCAPE);}
                case 40 -> {check(Math.abs(session().player().getPosition().getX()-dashStartX-1.62f)<.001f,"Dash distance changed after pause");check(session().player().getVitals().getStamina()==75,"Wrong dash charge/regen delay");check(session().enemies().getFirst().getHp()==45,"Player dash dealt damage");}
                case 42 -> key(Input.Keys.NUM_1);
                case 43 -> key(Input.Keys.NUM_2);
                case 45 -> {check(session().player().getVitals().getHp()==100,"HP potion restore");check(session().campaign().getHpPotions()==1&&session().campaign().getManaPotions()==2,"Shared potion cooldown");capture("phase2-potion-cooldown");}
                case 50 -> {hit(2,DamageType.PHYSICAL);hit(3,DamageType.MAGICAL);}
                case 52 -> {check(session().player().getVitals().getHp()==85,"Simultaneous hit protection");hit(4,DamageType.MAGICAL);capture("phase2-hurt-protection");}
                case 54 -> check(session().player().getVitals().getHp()==85,"Hurt window failed");
                case 110 -> key(Input.Keys.NUM_2);
                case 113 -> {check(session().campaign().getManaPotions()==1,"MP potion after cooldown");enemyClick();}
                case 114 -> key(Input.Keys.Q);
                case 116 -> click(16,10.5f);
                case 117 -> key(Input.Keys.SPACE);
                case 120 -> {session().enemies().forEach(e->e.receiveDamage(new DamageResult(9999)));session().tick(.001f,Vector2.Zero);carry=session().combat().snapshot();vitals=session().currentVitals();check(carry.attack()>0&&carry.skill()>0&&carry.dash()>0&&carry.potion()>0,"Missing carryover timer fixture");var portal=session().portals().getActivePortalHandle();session().player().getPosition().setX(portal.x());session().player().getPosition().setY(portal.y());key(Input.Keys.E);}
                case 123 -> {check(screen().flow().overlay()==GameplayFlow.Overlay.PORTAL,"Portal overlay");capture("phase2-portal-frozen");tap("Đi tiếp");}
                case 128 -> {check(session().definition().id().equals("c1_r2"),"Destination room");check(carry.equals(session().combat().snapshot()),"Same chapter reset timers during loading");check(vitals.hp==session().player().getVitals().getHp()&&vitals.mana==session().player().getVitals().getMana()&&vitals.stamina==session().player().getVitals().getStamina(),"Room change changed vitals");capture("phase2-room-carryover");}
                case 178 -> {check(Math.abs(session().combat().skillRemaining()-(carry.skill()-session().simulationTime()))<.001f,"Loading counted as combat");session().player().receiveDamage(new DamageResult(9999));}
                case 210 -> {check(session().room().getState()==RoomState.FAILED,"Failure state");capture("phase2-defeat");tap("Thử lại chương");}
                case 215 -> {check(session().definition().id().equals("c1_r1"),"Retry room");check(session().player().getVitals().getHp()==120&&session().player().getVitals().getMana()==40&&session().player().getVitals().getStamina()==100,"Retry refill");check(session().combat().skillRemaining()==0&&session().combat().dashRemaining()==0&&session().combat().potionRemaining()==0,"Retry timers");capture("phase2-retry");}
                case 220 -> game.startNewCampaign("mage");
                case 230 -> {session().tick(.8f,Vector2.Zero);session().player().getPosition().setX(6.5f);session().player().getPosition().setY(12.5f);screen().render(0);Gdx.input.getInputProcessor().keyDown(Input.Keys.D);key(Input.Keys.SPACE);}
                case 235 -> {Gdx.input.getInputProcessor().keyUp(Input.Keys.D);check(session().player().getPosition().getX()<=6.7001f,"Dash crossed wall");check(!session().combat().isDashing(),"Wall did not end dash");capture("phase2-wall-stop");}
                case 240 -> {System.out.println("PHASE2_NATIVE_PASS: WASD/Space, aim cancellation, pause mid-dash, potion gate/shared cooldown, injected-hit protection, real portal carryover and Retry, mage wall stop");Gdx.app.exit();}
            }
        }catch(Throwable e){failure=e;e.printStackTrace();Gdx.app.exit();}
    }
    private static void capture(String name){var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());try{PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"),name+".png").toString()),pixels,6,true);}finally{pixels.dispose();}}
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    @Override public void dispose(){game.dispose();if(failure!=null)throw new IllegalStateException("Phase2 native failed",failure);}
}
