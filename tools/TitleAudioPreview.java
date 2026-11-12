import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Font specimen and clickable soundboard; no gameplay or automatic loud playback. */
public final class TitleAudioPreview extends ApplicationAdapter {
    private final boolean capture;private Skin skin;private Stage stage;private int frames;private boolean failed;
    private final Map<String,Sound> sounds=new LinkedHashMap<>();private Label status;
    private TitleAudioPreview(boolean capture){this.capture=capture;}
    public static void main(String[] args) {
        boolean capture=java.util.Arrays.asList(args).contains("--capture");
        var config=new Lwjgl3ApplicationConfiguration();config.setTitle("Pyralis — Title font & SFX");
        config.setWindowedMode(1280,900);config.setInitialVisible(!capture);config.disableAudio(capture);config.setForegroundFPS(60);
        new Lwjgl3Application(new TitleAudioPreview(capture),config);
    }
    public void create() {
        try {
            skin=new Skin(Gdx.files.absolute(Path.of("assets/ui/pyralis-ui.json").toAbsolutePath().toString()));CheckTitleAudio.verify(skin);
            stage=new Stage(new FitViewport(1280,900));Gdx.input.setInputProcessor(stage);
            if(!capture)for(var cue:SfxCatalog.CUES)sounds.put(cue.id(),Gdx.audio.newSound(Gdx.files.absolute(Path.of("assets/audio/sfx/"+cue.id()+".wav").toAbsolutePath().toString())));
            Table back=new Table();back.setBackground(skin.getDrawable("panel"));place(back,16,16,1248,868);
            Label hero=label("PYRALIS","hero");hero.setFontScale(2);place(hero,36,778,1208,106);
            place(label("LÒNG ĐẤT TRO TÀN","title"),36,726,1208,52);
            place(label("VỆ BINH CỔNG TRO","title"),36,668,590,48);
            place(label("TƯ TẾ GIAM HỒN","title"),654,668,590,48);
            place(label("Ý THỨC VUA CŨ","title"),36,614,590,48);
            place(label("MŨI LỬA KHỞI NGUYÊN","title"),654,614,590,48);
            place(label("Ắ Ằ Ặ Ẳ Ẵ Ấ Ầ Ậ Ẩ Ẫ Ế Ễ Ợ Ữ Ỹ Đ  ·  0123456789","small"),36,570,1208,36);
            place(label("FONT TIÊU ĐỀ PIXEL — NHẤN NÚT ĐỂ NGHE TỪNG HIỆU ỨNG","small"),36,525,1208,36);
            int i=0;for(var cue:SfxCatalog.CUES) {
                TextButton button=new TextButton(String.format(java.util.Locale.ROOT,"%02d · %s",i+1,cue.name()),skin,"small");
                place(button,50+i%4*298,448-i/4*72,282,56);i++;
                button.addListener(new ChangeListener(){public void changed(ChangeEvent event,Actor actor){play(cue);}});
            }
            status=label("20 hiệu ứng · WAV mono 22.050 Hz / 16 bit · Nhấn Esc để dừng tiếng","small");place(status,36,98,1208,32);
            place(label("Pyralis Ember: chữ hoa có dấu Việt · Noto Sans: mô tả và cốt truyện","small"),36,48,1208,32);
        }catch(Exception e){failed=true;e.printStackTrace();Gdx.app.exit();}
    }
    private void play(SfxCatalog.Cue cue) {
        for(Sound sound:sounds.values())sound.stop();Sound sound=sounds.get(cue.id());
        if(sound!=null)sound.play((float)(cue.volume()*.8*.8));
        status.setText(cue.name()+" · "+cue.id()+" · "+cue.seconds()+" giây");
    }
    private Label label(String text,String style){Label label=new Label(text,skin,style);label.setAlignment(Align.center);return label;}
    private void place(Actor actor,int x,int y,int w,int h){actor.setBounds(x,y,w,h);stage.addActor(actor);}
    public void render() {
        if(failed)return;Gdx.gl.glClearColor(.05f,.06f,.08f,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE))for(Sound sound:sounds.values())sound.stop();
        stage.getViewport().apply();stage.act(Math.min(Gdx.graphics.getDeltaTime(),.05f));stage.draw();
        if(capture&&++frames==5) {
            Pixmap pixmap=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());
            try{PixmapIO.writePNG(Gdx.files.absolute(Path.of("art/previews/title-audio-preview.png").toAbsolutePath().toString()),pixmap,6,true);}finally{pixmap.dispose();}
            System.out.println("Captured title-audio-preview.png");Gdx.app.exit();
        }
    }
    public void resize(int width,int height){if(stage!=null)stage.getViewport().update(width,height,true);}
    public void dispose(){for(Sound sound:sounds.values())sound.dispose();if(stage!=null)stage.dispose();if(skin!=null)skin.dispose();if(failed)throw new IllegalStateException("Title/audio preview failed");}
}
