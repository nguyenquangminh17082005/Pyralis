import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.*;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.presentation.GameScreen;
import io.github.pyralis.model.EnemyCombatEntity;
import java.nio.file.Path;

/** Position/crit setup is a fixture. Every damage assertion uses real input and combat. */
public final class Phase1DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frame;
    private Throwable failure;
    private int heldHp;
    private Long beforeHud;
    public static void main(String[] args) {
        if(System.getProperty("pyralis.saveDir")==null) throw new IllegalStateException("Isolated save required");
        var config=new Lwjgl3ApplicationConfiguration(); config.setWindowedMode(1280,720);
        config.setInitialVisible(false); config.disableAudio(true); config.useVsync(false); config.setForegroundFPS(60);
        new Lwjgl3Application(new Phase1DesktopSmoke(),config);
    }
    @Override public void create(){ game.create(); }
    @Override public void resize(int width,int height){ game.resize(width,height); }
    private GameScreen screen(){ return (GameScreen)game.getScreen(); }
    private EnemyCombatEntity enemy(){ return screen().session().enemies().getFirst(); }
    private void prepare(float distance){
        var session=screen().session(); session.tick(.81f,Vector2.Zero);
        session.player().getBaseStats().setCritRate(0);
        session.player().getPosition().setX(enemy().getPosition().getX()-distance);
        session.player().getPosition().setY(enemy().getPosition().getY()); screen().render(0);
    }
    private Vector2 point(float x,float y){
        var viewport=screen().camera().viewport(); var p=viewport.project(new Vector2(x,y));
        return new Vector2(p.x,Gdx.graphics.getHeight()-p.y);
    }
    private void clickWorld(float x,float y,boolean release){
        var p=point(x,y); Gdx.input.setCursorPosition(Math.round(p.x),Math.round(p.y));
        var input=Gdx.input.getInputProcessor(); input.touchDown(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);
        if(release) input.touchUp(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);
    }
    private void clickEnemy(){ clickWorld(enemy().getPosition().getX(),enemy().getPosition().getY(),true); }
    private void key(int key){ var input=Gdx.input.getInputProcessor(); input.keyDown(key); input.keyUp(key); }
    @Override public void render(){
        if(failure!=null)return;
        try{
            if(game.getScreen() instanceof GameScreen s){game.audio().update();s.render(1f/60f);}else game.render();
            switch(++frame){
                case 5 -> game.startNewCampaign("fighter");
                case 10 -> prepare(1f);
                case 12 -> clickWorld(enemy().getPosition().getX(),enemy().getPosition().getY(),false);
                case 24 -> {check(enemy().getHp()==27,"Fighter one accepted hit");heldHp=enemy().getHp();capture("phase1-fighter-hit");}
                case 52 -> {check(enemy().getHp()==heldHp,"Held mouse repeated attack");Gdx.input.getInputProcessor().touchUp(0,0,0,Input.Buttons.LEFT);key(Input.Keys.Q);}
                case 54 -> {check(screen().skillPreview()!=null,"Fighter cone preview");capture("phase1-fighter-preview");clickEnemy();}
                case 57 -> capture("phase1-fighter-cleave");
                case 64 -> {
                    check(!enemy().isAlive(),"Fighter skill did not kill");
                    check(screen().session().player().getVitals().getMana()==28,"Skill mana consumed twice");
                    check(screen().session().campaign().getGold()==8,"Accepted death reward");
                    check(screen().selectedTargetId()==null,"Dead target retained");
                }
                case 80 -> game.startNewCampaign("mage");
                case 90 -> prepare(3f);
                case 92 -> clickEnemy();
                case 104 -> {check(!screen().session().combat().projectiles().isEmpty(),"Mage projectile not visible");capture("phase1-mage-bolt");}
                case 120 -> {check(enemy().getHp()==31,"Mage basic hit or damage type");check(screen().session().player().getVitals().getMana()==100,"Basic consumed mana");beforeHud=screen().selectedTargetId();Gdx.input.getInputProcessor().touchDown(80,80,0,Input.Buttons.LEFT);Gdx.input.getInputProcessor().touchUp(80,80,0,Input.Buttons.LEFT);}
                case 122 -> check(beforeHud.equals(screen().selectedTargetId()),"HUD click reached combat");
                case 125 -> key(Input.Keys.Q);
                case 127 -> {check(screen().skillPreview()!=null,"Mage line preview");capture("phase1-mage-preview");clickEnemy();}
                case 129 -> check(screen().session().player().getVitals().getMana()==80,"Flame cost before regeneration");
                case 133 -> capture("phase1-mage-flame");
                case 158 -> {check(enemy().getHp()==3,"Flame did not deal exactly 28");check(screen().session().player().getVitals().getMana()>=80 && screen().session().player().getVitals().getMana()<=83,"Flame mana regeneration");}
                case 165 -> clickEnemy();
                case 200 -> {check(!enemy().isAlive(),"Mage basic did not finish target");check(screen().session().campaign().getGold()==8,"Mage death reward");check(screen().session().combat().poolStats().active()==0,"Live projectile after hit");Gdx.graphics.setWindowedMode(1000,800);}
                case 207 -> {capture("phase1-resize");Gdx.input.getInputProcessor().touchDown(500,10,0,Input.Buttons.LEFT);Gdx.input.getInputProcessor().touchUp(500,10,0,Input.Buttons.LEFT);}
                case 209 -> {check(screen().selectedTargetId()==null,"Letterbox click reached world");key(Input.Keys.Q);}
                case 212 -> {key(Input.Keys.ESCAPE);check(!screen().flow().blocksGameplay(),"Escape did not cancel aim first");}
                case 215 -> {System.out.println("PHASE1_NATIVE_PASS: fighter/mage input, windup, hold, skill, mana, rewards, HUD, resize, letterbox");Gdx.app.exit();}
            }
        }catch(Throwable error){failure=error;error.printStackTrace();Gdx.app.exit();}
    }
    private static void capture(String name){
        var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        try{PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"),name+".png").toString()),pixels,6,true);}finally{pixels.dispose();}
    }
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    @Override public void dispose(){game.dispose();if(failure!=null)throw new IllegalStateException("Phase1 smoke failed",failure);}
}
