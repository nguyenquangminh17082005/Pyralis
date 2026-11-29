import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.economy.*;
import io.github.pyralis.world.*;
import java.nio.file.Path;
import java.nio.file.Files;
import java.lang.reflect.Field;

/** A1.1/A1.2: real AI room clear, then keyboard-driven movement with frozen combat. */
public final class ImproveP1ADesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private String mode = "BOOT", kind = "fighter";
    private GameScreen current;
    private CampaignPilot pilot;
    private Throwable failure;
    private int frames, ticks, step;
    private float time, startX, startY;
    private io.github.pyralis.combat.CombatCarryover timers;
    private int hp, mp, sta;
    private GameScreen previous;
    private final int[] keys = {Input.Keys.D, Input.Keys.A, Input.Keys.W, Input.Keys.S};
    public static void main(String[] args) {
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated save required");
        var c = new Lwjgl3ApplicationConfiguration();c.setWindowedMode(1280,720);c.setInitialVisible(false);
        c.disableAudio(true);c.useVsync(false);c.setForegroundFPS(60);
        new Lwjgl3Application(new ImproveP1ADesktopSmoke(),c);
    }
    @Override public void create() {game.create();}
    @Override public void resize(int w,int h) {game.resize(w,h);}
    private static Object field(Object owner,String name)throws Exception {
        Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);
    }
    private boolean left()throws Exception {return (boolean)field(field(current,"renderer"),"facingLeft");}
    private void key(int code,boolean down) {var input=Gdx.input.getInputProcessor();if(down)input.keyDown(code);else input.keyUp(code);}
    private void tap(int code) {key(code,true);key(code,false);}
    private TextButton find(Group group,String label) {
        for(Actor a:group.getChildren()) {
            if(a instanceof TextButton b&&label.equals(b.getText().toString()))return b;
            if(a instanceof Group g){var b=find(g,label);if(b!=null)return b;}
        }
        return null;
    }
    private void click(String label) {
        var stage=(Stage)((InputMultiplexer)Gdx.input.getInputProcessor()).getProcessors().first();
        var b=find(stage.getRoot(),label);check(b!=null&&!b.isDisabled(),"Missing UI button: "+label);
        var p=stage.stageToScreenCoordinates(b.localToStageCoordinates(new Vector2(b.getWidth()/2,b.getHeight()/2)));
        var input=Gdx.input.getInputProcessor();input.touchDown(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);
        input.touchUp(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);
    }
    private RoomPlaySession scene() {return current.session();}
    private void next(String next) {mode=next;frames=0;}
    private void frozen() {
        var v=scene().player().getVitals();
        check(scene().simulationTime()==time,"Combat clock advanced after clear");
        check(scene().combat().snapshot().equals(timers),"Cooldown/resource fractions or combat facing changed");
        check(v.getHp()==hp&&v.getMana()==mp&&v.getStamina()==sta,"Vitals advanced after clear");
        check(scene().combat().projectiles().isEmpty(),"Projectile survived room clear");
    }
    @Override public void render() {
        if(failure!=null)return;
        try {
            if(game.getScreen() instanceof GameScreen s)current=s;
            switch(mode) {
                case "BOOT" -> {game.startNewCampaign("mage");next("GAP");return;}
                case "GAP" -> {
                    if(current==null)return;
                    scene().tick(.81f,Vector2.Zero);
                    var enemy=scene().enemies().getFirst();
                    // Fixture only positions the caster; HP loss comes from an actual accepted skill.
                    scene().player().getPosition().setX(enemy.getPosition().getX()-3);
                    scene().player().getPosition().setY(enemy.getPosition().getY());
                    int before=enemy.getHp();
                    scene().combat().requestSkill(new WorldPoint(enemy.getPosition().getX(),enemy.getPosition().getY()));
                    for(int i=0;i<25;i++)scene().tick(1f/60f,Vector2.Zero);
                    current.render(0);
                    check(enemy.getHp()<before,"Skill fixture did not hit");
                    var label=(Label)field(field(current,"hud"),"target");
                    check(current.selectedTargetId()==null&&label.getText().length()==0,"Baseline target-only HP behavior changed; inspect FIX-02");
                    capture("fix02-skill-hit-no-target-hp");
                    System.out.println("A1.1 FIX-02: actual mage skill reduced mob HP without selected target; target HP label remains empty.");
                    String saved=Files.readString(Path.of(System.getProperty("pyralis.saveDir"),"save.json"));
                    var denied=new UpgradeService(game.saves(),()->game.getScreen() instanceof ClassStatsScreen).purchase("mage",EconomyCatalog.Track.HP,0);
                    check(!denied.success()&&"MENU_ONLY".equals(denied.code()),"Upgrade outside main menu accepted");
                    check(saved.equals(Files.readString(Path.of(System.getProperty("pyralis.saveDir"),"save.json"))),"Denied upgrade mutated save");
                    System.out.println("A1.1 RULE-01: runtime service rejects non-menu request without save mutation; no D fix implied.");
                    game.startNewCampaign(kind);current=null;next("ATTACH");return;
                }
                case "ATTACH" -> {
                    if(current==null)return;
                    if(current==previous)return;
                    var t=RoomTemplates.byId(scene().definition().mapPath().replace("maps/","").replace(".tmx",""));
                    pilot=new CampaignPilot(new CollisionNavigationAdapter(scene().geometry().collision(),t.width(),t.height()));
                    ticks=0;next("CLEAR");return;
                }
                case "CLEAR" -> {
                    for(int i=0;i<30&&(scene().room().getState()==RoomState.LOADING||scene().room().getState()==RoomState.ACTIVE);i++) {
                        pilot.step(scene(),1f/60f);if(++ticks>120*60)throw new IllegalStateException("Pilot timeout");
                    }
                    current.render(0);
                    if(scene().room().getState()==RoomState.FAILED)throw new IllegalStateException("Pilot died");
                    if(scene().room().getState()!=RoomState.PORTAL_READY)return;
                    // Empty map position isolates keyboard movement from incidental wall contact.
                    scene().player().getPosition().setX(16.5f);scene().player().getPosition().setY(10.5f);
                    current.render(0);time=scene().simulationTime();timers=scene().combat().snapshot();
                    var v=scene().player().getVitals();hp=v.getHp();mp=v.getMana();sta=v.getStamina();step=0;
                    startX=16.5f;startY=10.5f;key(keys[step],true);next("MOVE");return;
                }
            }
            current.render(1f/60f);frames++;
            if(mode.equals("MOVE")&&frames==12) {
                key(keys[step],false);frozen();
                float x=scene().player().getPosition().getX(),y=scene().player().getPosition().getY();
                check(switch(step){case 0->x>startX;case 1->x<startX;case 2->y>startY;default->y<startY;},"Keyboard did not move player");
                check(Math.abs(current.camera().camera().position.x-x)<.001f
                        &&Math.abs(current.camera().camera().position.y-y)<.001f,"Camera stopped following clear-room walking");
                boolean expected=step>0;
                capture(kind+"-"+scene().definition().id()+"-clear-direction-"+step);
                check(left()==expected,"FIX-01: sprite facing wrong after clear, step="+step+" class="+kind);
                startX=x;startY=y;
                if(++step<4){key(keys[step],true);next("MOVE");}
                else next("IDLE");
            } else if(mode.equals("IDLE")&&frames==12) {
                frozen();check(left(),"Idle lost last horizontal facing");
                var move=(Vector2)field(current,"movement");check(move.isZero(),"Idle retained walking input");
                tap(Input.Keys.ESCAPE);next("PAUSED");
            } else if(mode.equals("PAUSED")&&frames==12) {
                frozen();check(current.flow().blocksGameplay()&&left(),"Pause lost facing/block");
                tap(Input.Keys.ESCAPE);next("RESUMED");
            } else if(mode.equals("RESUMED")&&frames==3) {
                frozen();check(!current.flow().blocksGameplay()&&left(),"Resume reset cleared-room facing");
                scene().player().getPosition().setX(scene().geometry().portalSpawn().x());
                scene().player().getPosition().setY(scene().geometry().portalSpawn().y());
                current.render(0);tap(Input.Keys.E);next("PORTAL");
            } else if(mode.equals("PORTAL")&&frames==3) {
                frozen();check(current.flow().overlay()==GameplayFlow.Overlay.PORTAL&&left(),"Portal dialog reset facing");
                tap(Input.Keys.ESCAPE);next("CLOSED");
            } else if(mode.equals("CLOSED")&&frames==3) {
                frozen();check(!current.flow().blocksGameplay()&&left(),"Portal close reset facing");
                if(scene().definition().id().equals("c1_r1")){tap(Input.Keys.E);next("NEXT_ROOM");return;}
                tap(Input.Keys.E);next("SHOP_PORTAL");
            } else if(mode.equals("NEXT_ROOM")&&frames==3) {
                previous=current;click("Đi tiếp");next("ATTACH");
            } else if(mode.equals("SHOP_PORTAL")&&frames==3) {
                frozen();click("Cửa hàng");next("SHOP");
            } else if(mode.equals("SHOP")&&frames==6) {
                frozen();check(current.flow().overlay()==GameplayFlow.Overlay.SHOP&&left(),"Shop reset facing");
                capture(kind+"-shop-frozen");tap(Input.Keys.ESCAPE);next("SHOP_BACK");
            } else if(mode.equals("SHOP_BACK")&&frames==3) {
                frozen();check(current.flow().overlay()==GameplayFlow.Overlay.PORTAL&&left(),"Shop close reset facing");
                tap(Input.Keys.ESCAPE);next("SHOP_DONE");
            } else if(mode.equals("SHOP_DONE")&&frames==3) {
                frozen();check(!current.flow().blocksGameplay()&&left(),"Shop/portal close reset facing");
                tap(Input.Keys.SPACE);next("DENIED_DASH");
            } else if(mode.equals("DENIED_DASH")&&frames==3) {
                frozen();check(!scene().combat().isDashing(),"Clear room accepted dash");
                System.out.println("A1.2 PASS "+kind+": R1/R2 real AI clears; WASD positions/sprite/camera; vertical/idle retain facing; pause/portal/shop preserve facing; denied clear-room dash; combat/vitals/timers unchanged.");
                if(kind.equals("fighter")){kind="mage";game.startNewCampaign(kind);current=null;next("ATTACH");}
                else {System.out.println("IMPROVE_P1_A_NATIVE_PASS");Gdx.app.exit();}
            }
        } catch(Throwable e) {failure=e;e.printStackTrace();Gdx.app.exit();}
    }
    private static void capture(String name) {
        var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        try{PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"),name+".png").toString()),pixels,6,true);}finally{pixels.dispose();}
    }
    private static void check(boolean value,String message) {if(!value)throw new IllegalStateException(message);}
    @Override public void dispose() {game.dispose();if(failure!=null)throw new IllegalStateException("A Phase1 verification failed",failure);}
}
