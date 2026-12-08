import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.presentation.*;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.progression.RoomState;
import java.nio.file.Path;

/** Isolated native UI/transaction fixtures; enemy damage below does not validate combat/AI. */
public final class E5DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frame;
    private float readerOffset;
    private String savedBeforeReplay;
    private float frozenTime;
    private Throwable failure;
    public static void main(String[] args) {
        if (System.getProperty("pyralis.saveDir") == null) throw new IllegalStateException("Isolated save required");
        var config = new Lwjgl3ApplicationConfiguration(); config.setWindowedMode(1280, 720);
        config.setInitialVisible(false); config.disableAudio(false); config.useVsync(false); config.setForegroundFPS(60);
        new Lwjgl3Application(new E5DesktopSmoke(), config);
    }
    @Override public void create() {
        var catalog = new io.github.pyralis.audio.AudioCatalog(java.nio.file.Files.exists(Path.of(System.getProperty("pyralis.assets"), "data/audio.json")) ? readAudio() : "");
        var settings = new io.github.pyralis.audio.SettingsRepository(Path.of(System.getProperty("pyralis.saveDir")), catalog.defaults());
        check(settings.save(new io.github.pyralis.audio.AudioSettings(.15f,.5f,.2f)).success(), "Seed quiet isolated mix");
        game.create(); var profile = new ProfileDto(); profile.soulBalance = 20;
        check(game.saves().saveCheckpoint(profile, null).success(), "Seed isolated profile"); game.showMainMenu("");
    }
    @Override public void resize(int width, int height) { game.resize(width, height); }
    private GameScreen screen() { return (GameScreen) game.getScreen(); }
    private Stage stage() { var processor = Gdx.input.getInputProcessor(); return processor instanceof Stage s ? s : (Stage) ((InputMultiplexer) processor).getProcessors().first(); }
    private TextButton find(Group group, String key, boolean byName) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof TextButton button && (byName ? key.equals(button.getName()) : key.equals(button.getText().toString()))) return button;
            if (actor instanceof Group nested) { var found = find(nested, key, byName); if (found != null) return found; }
        }
        return null;
    }
    private void click(String label) { fire(find(stage().getRoot(), label, false)); }
    private void named(String name) { fire(find(stage().getRoot(), name, true)); }
    private void fire(TextButton button) { check(button != null && !button.isDisabled(), "Enabled button missing"); button.fire(new ChangeListener.ChangeEvent()); }
    private void key(int code) { Gdx.input.getInputProcessor().keyDown(code); Gdx.input.getInputProcessor().keyUp(code); }
    private void clearRoom() {
        screen().session().tick(1, Vector2.Zero);
        screen().session().enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(99999)));
        screen().session().tick(0, Vector2.Zero);
    }
    private void portal() {
        var portal = screen().session().portals().getActivePortalHandle(); check(portal != null, "Missing portal");
        screen().session().player().getPosition().setX(portal.x()); screen().session().player().getPosition().setY(portal.y()); key(Input.Keys.E);
    }
    @Override public void render() {
        try {
            game.render(); frame++;
            switch (frame) {
                case 10 -> { check(game.audio().status().isEmpty(), "Audio unavailable: " + game.audio().status()); check(game.audio().loadedSounds() == 20, "Load20 sounds once"); check(game.audio().musicPlaying(), "Music stream not playing"); click("Thiết lập"); }
                case 15 -> { volume(0,.25f); volume(1,.5f); volume(2,.2f); }
                case 16 -> capture("e5-settings");
                case 20 -> click("Lưu âm lượng");
                case 25 -> { check(Math.abs(game.settings().load().settings().master()-.25f)<.001f, "Settings persisted"); capture("e5-menu"); click("Thiết lập"); }
                case 30 -> { volume(0,0); check(!game.audio().musicPlaying(), "Mute music"); check(game.audio().activeVoices()==0, "Mute voices"); click("Thử hiệu ứng"); }
                case 31 -> capture("e5-muted");
                case 35 -> click("Hủy thay đổi");
                case 40 -> { check(game.audio().settings().master()>.24f && game.audio().musicPlaying(), "Cancel restores mix"); click("Thiết lập"); }
                case 45 -> { java.nio.file.Files.createDirectory(savePath("settings.json.tmp")); volume(0,.2f); click("Lưu âm lượng"); }
                case 50 -> { check(game.settings().load().settings().master()>.24f, "Failed settings save overwrote file"); capture("e5-settings-save-failed"); java.nio.file.Files.delete(savePath("settings.json.tmp")); click("Lưu âm lượng"); }
                case 55 -> { check(Math.abs(game.settings().load().settings().master()-.2f)<.001f,"Settings retry"); click("Credits & nguồn"); }
                case 60 -> { capture("e5-credits"); Gdx.input.getInputProcessor().scrolled(0,12); Gdx.graphics.setWindowedMode(1000,800); }
                case 65 -> { capture("e5-credits-resize"); click("Quay lại menu"); }
                case 70 -> { Gdx.graphics.setWindowedMode(1280,720); game.startNewCampaign("mage"); }
                case 80 -> { screen().session().tick(1,Vector2.Zero); screen().session().player().getVitals().modifyHp(-40,85); screen().session().player().getVitals().modifyMana(-50,100); }
                case 85 -> key(Input.Keys.NUM_1);
                case 86 -> { screen().session().tick(1.01f,Vector2.Zero); screen().session().player().getVitals().setInitialMana(50,100); key(Input.Keys.NUM_2); }
                case 90 -> {
                    check(screen().session().campaign().getHpPotions()==1 && screen().session().campaign().getManaPotions()==1,"Potion inventory");
                    check(screen().session().player().getVitals().getHp()==85 && screen().session().player().getVitals().getMana()>=90 && screen().session().player().getVitals().getMana()<=94,"Potion restoration plus active mana regeneration");
                    var event = new io.github.pyralis.audio.CombatAudioEvent(screen().session().room().getRoomInstanceId(),"native-accepted-bolt",io.github.pyralis.audio.CombatAudioEvent.Kind.MAGE_BOLT);
                    check(screen().acceptCombatAudio(event),"Accepted combat audio"); check(!screen().acceptCombatAudio(event),"Duplicate combat audio");
                    check(!screen().acceptCombatAudio(new io.github.pyralis.audio.CombatAudioEvent("stale","old",io.github.pyralis.audio.CombatAudioEvent.Kind.HIT)),"Old room audio"); capture("e5-room-potions"); key(Input.Keys.ESCAPE);
                }
                case 95 -> { frozenTime = screen().session().simulationTime(); click("Âm lượng"); }
                case 100 -> { key(Input.Keys.ESCAPE); check(screen().flow().overlay()==GameplayFlow.Overlay.PAUSE,"Settings Esc resumed combat"); check(screen().session().simulationTime()==frozenTime,"Pause settings tick"); capture("e5-pause-settings"); volume(0,0); click("Lưu âm lượng"); }
                case 105 -> { check(screen().flow().overlay()==GameplayFlow.Overlay.PAUSE,"Settings closed pause"); game.pause(); game.resume(); check(!game.audio().musicPlaying(),"Mute after focus"); click("Âm lượng"); }
                case 110 -> { volume(0,.2f); click("Lưu âm lượng"); }
                case 115 -> click("Chơi tiếp");
                case 120 -> clearRoom();
                case 125 -> { capture("e5-portal"); portal(); }
                case 130 -> click("Đi tiếp");
                case 140 -> { clearRoom(); screen().session().campaign().creditReward("native-shop-budget",1000,0); }
                case 145 -> portal();
                case 150 -> click("Cửa hàng");
                case 155 -> named("buy-staff_silver");
                case 160 -> click("Đồng ý");
                case 165 -> { check(screen().session().campaign().getWeaponId().equals("staff_silver"),"Shop commit"); capture("e5-shop"); click("Đi tiếp"); }
                case 175 -> screen().session().player().receiveDamage(new DamageResult(9999));
                case 205 -> { capture("e5-defeat"); click("Thử lại chương"); }
                case 215 -> { check(screen().session().campaign().getWeaponId().equals("staff_bronze"),"Retry gear reset"); check(game.audio().loadedSounds()==20,"Reloaded/leaked sounds on Retry"); capture("e5-retry"); game.startNewCampaign("fighter"); }
                case 225 -> { screen().session().tick(1,Vector2.Zero); check(screen().acceptCombatAudio(new io.github.pyralis.audio.CombatAudioEvent(screen().session().room().getRoomInstanceId(),"native-swing",io.github.pyralis.audio.CombatAudioEvent.Kind.SWORD_SWING)),"Fighter audio hook"); }
                case 230 -> reachBoss();
                case 240 -> clearRoom();
                case 245 -> { check(screen().storyReader()!=null,"Story with audio"); capture("e5-story"); click("Bỏ qua"); }
                case 250 -> portal();
                case 255 -> click("Đi tiếp");
                case 265 -> { check(game.loadSaveData().profile.soulBalance==50,"Soul bank with audio"); check(game.audio().musicPlaying(),"Music across chapter"); game.pause(); check(!game.audio().musicPlaying(),"Focus did not pause music"); }
                case 270 -> { game.resume(); check(game.audio().musicPlaying(),"Music did not resume"); check(screen().flow().overlay()==GameplayFlow.Overlay.PAUSE,"Focus resumed gameplay"); }
                case 275 -> { check(game.audio().loadedSounds()==20,"One Sound per cue"); check(Math.abs(game.settings().load().settings().master()-.2f)<.001f,"Settings reload"); System.out.println("E5 REAL-AUDIO native smoke PASSED:20 loaded Sounds, streaming Music, gains/mute/focus, settings save/cancel/IO retry, pause settings/input, credits, real potion/shop/portal/defeat/Retry, both class audio hooks and story bank. Combat attack callbacks and traversal use explicit fixtures, not combat proof. Human listening still required."); Gdx.app.exit(); }
                default -> { if (frame > 450) throw new IllegalStateException("Timeout"); }
            }
        } catch (Throwable error) { failure = error; error.printStackTrace(); Gdx.app.exit(); }
    }
    private static String readAudio() { try { return java.nio.file.Files.readString(Path.of(System.getProperty("pyralis.assets"),"data/audio.json")); } catch(Exception error) { throw new IllegalStateException(error); } }
    private void volume(int index, float value) { var slider=(com.badlogic.gdx.scenes.scene2d.ui.Slider)stage().getRoot().findActor("volume-"+index); check(slider!=null,"Volume slider missing"); slider.setValue(value); }
    private void tap(String label) {
        var button = find(stage().getRoot(), label, false); check(button != null, "Tap button missing");
        var point = stage().stageToScreenCoordinates(button.localToStageCoordinates(new Vector2(button.getWidth()/2, button.getHeight()/2)));
        var input = Gdx.input.getInputProcessor(); input.touchDown(Math.round(point.x), Math.round(point.y), 0, Input.Buttons.LEFT);
        input.touchUp(Math.round(point.x), Math.round(point.y), 0, Input.Buttons.LEFT);
    }
    private Path savePath(String name) { return Path.of(System.getProperty("pyralis.saveDir"), name); }
    private void checkGlyphs() {
        var font = game.skin().getFont("default-font");
        for (var story : io.github.pyralis.story.StoryCatalog.load().all()) for (char ch : (story.text() + story.title()).toCharArray())
            if (!Character.isWhitespace(ch)) check(font.getData().hasGlyph(ch), "Missing Vietnamese story glyph: " + ch);
    }
    private void reachBoss() {
        var campaign = screen().session().campaign();
        while (!campaign.getCurrentRoomId().endsWith("_r4")) {
            var room = new io.github.pyralis.progression.RoomSession(io.github.pyralis.progression.RoomCatalog.room(campaign.getCurrentRoomId()));
            var ids = java.util.stream.LongStream.range(10, 10 + room.getDefinition().enemies().size()).boxed().toList();
            room.completeSpawn(ids); room.updateLoadingCountdown(1);
            ids.forEach(id -> room.onEnemyDied(room.getRoomInstanceId(), id)); room.finishCombatTick(true, campaign);
            var def = room.getDefinition();
            var context = new io.github.pyralis.progression.TransitionContext(campaign.getCampaignId(), def.id(), def.chapterId(), def.nextRoomId(), def.chapterId(), false);
            check(new io.github.pyralis.progression.CampaignTransactions(game.saves()).advance(campaign, room, context).success(), "Normal-room fixture transition");
        }
        game.openRoom(campaign, null);
    }
    private static void capture(String name) {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"), name + ".png").toString()), pixels, 6, true); }
        finally { pixels.dispose(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    @Override public void dispose() { game.dispose(); if (failure != null) throw new IllegalStateException("E5 smoke failed", failure); }
}
