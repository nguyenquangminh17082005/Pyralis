import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Runnable Scene2D design preview. This is deliberately separate from the gameplay prototype. */
public final class PyralisUiDemo extends ApplicationAdapter {
    final boolean capture;Skin skin;Stage stage;String view="hud";boolean mage=false,boss=false;
    int gold=190,weaponTier=1,armorTier=1,hpPotions=2,mpPotions=2;float hp=95,mp=28,stamina=75;
    final Map<String,Integer> stock=new HashMap<>();final Map<String,Texture> textures=new HashMap<>();
    int frames=0,captureStep=0;private boolean failed=false;
    PyralisUiDemo(boolean capture){this.capture=capture;reset();}
    public static void main(String[] args) {
        boolean capture=java.util.Arrays.asList(args).contains("--capture");
        var config=new Lwjgl3ApplicationConfiguration();config.setTitle("Pyralis — UI preview (F1/F2/F3/F4/F5)");
        config.setWindowedMode(1280,720);config.setInitialVisible(!capture);config.setForegroundFPS(60);config.useVsync(false);
        new Lwjgl3Application(new PyralisUiDemo(capture),config);
    }
    public void create() {
        try {
            skin=new Skin(Gdx.files.absolute(Path.of("assets/ui/pyralis-ui.json").toAbsolutePath().toString()));
            UiKitCheck.verify(skin);stage=new Stage(new FitViewport(1280,720));Gdx.input.setInputProcessor(stage);
            for(String path:new String[]{"characters/fighter","characters/mage","enemies/ash-soldier","enemies/cinder-archer","enemies/lost-priest","bosses/ash-gate-warden"}) {
                Texture t=new Texture(Gdx.files.absolute(Path.of("assets/textures/"+path+".png").toAbsolutePath().toString()));t.setFilter(Texture.TextureFilter.Nearest,Texture.TextureFilter.Nearest);textures.put(path,t);
            }
            show();
        }catch(Exception e){failed=true;e.printStackTrace();Gdx.app.exit();}
    }
    void reset(){gold=190;weaponTier=1;armorTier=1;hpPotions=2;mpPotions=2;hp=mage?68:95;mp=mage?72:28;stamina=mage?60:75;stock.clear();for(var i:UiItemCatalog.ITEMS)stock.put(i.id(),i.stock());}
    String weaponId(){return (mage?"staff_":"sword_")+new String[]{"","bronze","silver","gold","diamond"}[weaponTier];}
    String armorId(){return "armor_"+new String[]{"","bronze","silver","gold","diamond"}[armorTier];}
    void show(){stage.clear();if(view.equals("shop"))UiShopView.show(this);else if(view.equals("icons"))UiDemoViews.icons(this);else UiDemoViews.hud(this);}
    public void render() {
        if(failed)return;Gdx.gl.glClearColor(.055f,.07f,.09f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if(!capture)input();stage.getViewport().apply();background();stage.act(Math.min(Gdx.graphics.getDeltaTime(),.05f));stage.draw();
        if(capture&&++frames%5==0)captureFrame();
    }
    private void input() {
        if(Gdx.input.isKeyJustPressed(Input.Keys.F1)){view="hud";boss=false;show();}
        if(Gdx.input.isKeyJustPressed(Input.Keys.F2)){view="shop";show();}
        if(Gdx.input.isKeyJustPressed(Input.Keys.F3)){view="icons";show();}
        if(Gdx.input.isKeyJustPressed(Input.Keys.F4)){mage=!mage;reset();show();}
        if(Gdx.input.isKeyJustPressed(Input.Keys.F5)){view="hud";boss=true;show();}
        if(view.equals("hud")) {
            if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)&&hpPotions>0&&hp<(mage?85:120)){hp=Math.min(mage?85:120,hp+40);hpPotions--;show();}
            if(Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)&&mpPotions>0&&mp<(mage?100:40)){mp=Math.min(mage?100:40,mp+40);mpPotions--;show();}
            if(Gdx.input.isKeyJustPressed(Input.Keys.Q)&&mp>=(mage?20:12)){mp-=mage?20:12;show();}
            if(Gdx.input.isKeyJustPressed(Input.Keys.SPACE)&&stamina>=25){stamina-=25;show();}
        }
    }
    private void background() {
        var batch=stage.getBatch();batch.setProjectionMatrix(stage.getCamera().combined);batch.begin();var white=skin.getRegion("white");
        for(int y=0;y<720;y+=48)for(int x=0;x<1280;x+=48){batch.setColor(((x/48+y/48)&1)==0?new Color(.13f,.16f,.18f,1):new Color(.15f,.18f,.20f,1));batch.draw(white,x+1,y+1,46,46);}
        batch.setColor(Color.WHITE);
        if(view.equals("hud")) {
            actor(batch,mage?"characters/mage":"characters/fighter",64,0,610,285,3,32,60);
            if(boss)actor(batch,"bosses/ash-gate-warden",96,0,890,390,3,48,90);
            else {actor(batch,"enemies/ash-soldier",64,0,900,410,3,32,60);actor(batch,"enemies/cinder-archer",64,0,360,325,3,32,60);actor(batch,"enemies/lost-priest",64,0,750,540,3,32,60);}
        }
        batch.end();
    }
    private void actor(com.badlogic.gdx.graphics.g2d.Batch batch,String path,int cell,int frame,int x,int ground,int zoom,int ax,int ay) {
        TextureRegion r=new TextureRegion(textures.get(path),frame%4*cell,frame/4*cell,cell,cell);batch.draw(r,x-ax*zoom,ground-(cell-ay)*zoom,cell*zoom,cell*zoom);
    }
    private void captureFrame() {
        String[] names={"ui-hud","ui-boss-hud","ui-shop-fighter","ui-shop-mage","ui-components"};
        Pixmap pixmap=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
        try{PixmapIO.writePNG(Gdx.files.absolute(Path.of("art/previews/"+names[captureStep]+".png").toAbsolutePath().toString()),pixmap,6,true);}finally{pixmap.dispose();}
        System.out.println("Captured "+names[captureStep]);captureStep++;
        if(captureStep==names.length){Gdx.app.exit();return;}
        if(captureStep==1){boss=true;view="hud";}else if(captureStep==2){boss=false;view="shop";}else if(captureStep==3){mage=true;reset();view="shop";}else{view="icons";}show();
    }
    public void resize(int width,int height){if(stage!=null)stage.getViewport().update(width,height,true);}
    public void dispose(){if(stage!=null)stage.dispose();if(skin!=null)skin.dispose();for(Texture t:textures.values())t.dispose();if(failed)throw new IllegalStateException("UI preview failed");}
}
