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
public final class E4DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frame;
    private float readerOffset;
    private String savedBeforeReplay;
    private float frozenTime;
    private Throwable failure;
    public static void main(String[] args) {
        if (System.getProperty("pyralis.saveDir") == null) throw new IllegalStateException("Isolated save required");
        var config = new Lwjgl3ApplicationConfiguration(); config.setWindowedMode(1280, 720);
        config.setInitialVisible(false); config.disableAudio(true); config.useVsync(false); config.setForegroundFPS(60);
        new Lwjgl3Application(new E4DesktopSmoke(), config);
    }
    @Override public void create() {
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
                case 10 -> click("Nhật ký");
                case 15 -> { check(find(stage().getRoot(), "journal-memory_01", true).isDisabled(), "Locked journal"); capture("e4-journal-locked"); click("Quay lại menu"); }
                case 20 -> game.startNewCampaign("fighter");
                case 30 -> reachBoss();
                case 40 -> screen().session().tick(1, Vector2.Zero);
                case 45 -> { java.nio.file.Files.createDirectory(savePath("save.json.tmp")); clearRoom(); }
                case 50 -> { check(screen().storyReader() == null, "Reader appeared before unlock save"); check(!game.loadSaveData().profile.unlockedStoryIds.contains("memory_01"), "Failed unlock saved"); capture("e4-unlock-save-failed"); }
                case 55 -> { java.nio.file.Files.delete(savePath("save.json.tmp")); click("Thử lưu lại"); }
                case 60 -> {
                    check(screen().storyReader() != null && !screen().storyReader().playback().scrolling(), "Memory1 should fit static");
                    check(game.loadSaveData().profile.unlockedStoryIds.contains("memory_01"), "Unlock before display");
                    frozenTime = screen().session().simulationTime(); checkGlyphs(); capture("e4-memory01-static");
                }
                case 65 -> { check(screen().session().simulationTime() == frozenTime, "Story advanced simulation"); key(Input.Keys.W); key(Input.Keys.Q); }
                case 70 -> { tap("Bỏ qua"); check(screen().selectedTargetId() == null && screen().skillPreview() == null, "Story leaked input"); }
                case 75 -> portal();
                case 80 -> click("Đi tiếp");
                case 85 -> { check(game.loadSaveData().profile.soulBalance == 50, "Chapter1 bank"); game.showMainMenu(""); }
                case 90 -> click("Nhật ký");
                case 95 -> { check(!find(stage().getRoot(), "journal-memory_01", true).isDisabled(), "Journal unlock reload"); check(find(stage().getRoot(), "journal-memory_02", true).isDisabled(), "Future story locked"); capture("e4-journal-one-unlocked"); savedBeforeReplay = java.nio.file.Files.readString(savePath("save.json")); named("journal-memory_01"); }
                case 100 -> capture("e4-journal-replay-static");
                case 105 -> { click("Đóng"); check(savedBeforeReplay.equals(java.nio.file.Files.readString(savePath("save.json"))), "Replay wrote save"); click("Quay lại menu"); }
                case 110 -> game.continueCampaign();
                case 120 -> reachBoss();
                case 130 -> clearRoom();
                case 135 -> { check(screen().storyReader() != null, "Memory2 reader"); screen().storyReader().playback().advance(12); capture("e4-memory02"); }
                case 140 -> { if(screen().storyReader().playback().scrolling()) click("Tạm dừng chữ"); readerOffset = screen().storyReader().playback().offset(); }
                case 150 -> { check(screen().storyReader().playback().offset() == readerOffset, "Pause text"); click("Bỏ qua"); }
                case 155 -> portal();
                case 160 -> click("Đi tiếp");
                case 170 -> { check(game.loadSaveData().profile.soulBalance == 80, "Chapter2 bank"); reachBoss(); }
                case 180 -> clearRoom();
                case 185 -> { check(screen().storyReader().playback().scrolling(), "Final credits must scroll"); screen().storyReader().playback().advance(12); }
                case 190 -> { capture("e4-memory03-scrolling"); screen().pause(); readerOffset = screen().storyReader().playback().offset(); }
                case 200 -> { check(screen().storyReader().playback().offset() == readerOffset, "Focus loss paused credits"); screen().resume(); click("Chạy tiếp chữ"); }
                case 205 -> screen().storyReader().playback().advance(10000);
                case 210 -> { check(screen().storyReader().playback().finished(), "Credits finish"); capture("e4-memory03-end"); java.nio.file.Files.createDirectory(savePath("save.json.tmp")); click("Tiếp tục"); }
                case 215 -> { check(screen().session().room().getState() == RoomState.STORY, "Failed final bank showed victory"); check(screen().storyReader() != null, "Failed final bank closed reader"); check(game.loadSaveData().profile.soulBalance == 80, "Failed final bank changed wallet"); check(screen().session().campaign().getSoulsEarnedInChapter() == 30, "Failed final bank lost pending"); capture("e4-victory-save-failed"); java.nio.file.Files.delete(savePath("save.json.tmp")); }
                case 220 -> click("Bỏ qua");
                case 225 -> { check(screen().flow().overlay() == GameplayFlow.Overlay.VICTORY, "Final victory view"); check(game.loadSaveData().profile.soulBalance == 110, "Final bank exact"); check(game.loadSaveData().checkpoint == null && !game.canContinue(), "Victory Continue cleared"); check(game.loadSaveData().profile.unlockedStoryIds.size() == 3, "All memories saved"); capture("e4-victory"); }
                case 230 -> click("Nhật ký");
                case 235 -> { capture("e4-journal-all-unlocked"); savedBeforeReplay = java.nio.file.Files.readString(savePath("save.json")); named("journal-memory_03"); }
                case 240 -> { var pane = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane)stage().getRoot().findActor("story-scroll"); check(pane.getScrollY() == 0, "Replay auto-scrolled"); Gdx.input.getInputProcessor().scrolled(0, 8); }
                case 245 -> { var pane = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane)stage().getRoot().findActor("story-scroll"); check(pane.getScrollY() > 0, "Replay wheel not working"); capture("e4-journal-manual-scroll"); Gdx.graphics.setWindowedMode(1000, 800); }
                case 250 -> { capture("e4-reader-resize"); check(savedBeforeReplay.equals(java.nio.file.Files.readString(savePath("save.json"))), "Final replay changed save"); click("Đóng"); click("Quay lại menu"); }
                case 255 -> { check(!game.canContinue(), "Menu Continue after victory"); capture("e4-menu-completed"); click("Chơi mới"); }
                case 260 -> game.startNewCampaign("mage");
                case 270 -> { check(screen().session().campaign().getProfileSnapshot().soulBalance == 110, "New game lost saved Soul"); check(screen().session().campaign().getProfileSnapshot().unlockedStoryIds.size() == 3, "New game lost journal"); check(screen().session().campaign().getGold() == 0, "New game gold"); capture("e4-new-game"); System.out.println("E4 native smoke PASSED: three actual story readers, static/credits/pause/focus, unlock IO failure/retry, skip, source portal, journal lock/reload/manual wheel/no writes, final bank failure/retry/victory, new game and resize. Enemy damage/normal-room traversal are isolated fixtures, not combat proof."); Gdx.app.exit(); }
                default -> { if (frame > 450) throw new IllegalStateException("Timeout"); }
            }
        } catch (Throwable error) { failure = error; error.printStackTrace(); Gdx.app.exit(); }
    }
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
    @Override public void dispose() { game.dispose(); if (failure != null) throw new IllegalStateException("E4 smoke failed", failure); }
}
