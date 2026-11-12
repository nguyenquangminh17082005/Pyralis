import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.RoomState;
import io.github.pyralis.world.WorldPoint;
import java.nio.file.Path;

/** Deterministic native presentation fixture. Damage/rewards here are test inputs, not production keys. */
public final class E2DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frames;
    private float pausedTime, deadTime;
    private int wallet;
    private Long selectedBeforeHud;
    private Throwable failure;
    public static void main(String[] args) {
        if (System.getProperty("pyralis.saveDir") == null) throw new IllegalStateException("Isolated save path required");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(1280, 720); config.setInitialVisible(false); config.disableAudio(true);
        config.useVsync(false); config.setForegroundFPS(60);
        new Lwjgl3Application(new E2DesktopSmoke(), config);
    }
    @Override public void create() { game.create(); }
    @Override public void resize(int width, int height) { game.resize(width, height); }
    private GameScreen screen() { return (GameScreen) game.getScreen(); }
    private Stage stage() { return (Stage) ((InputMultiplexer) Gdx.input.getInputProcessor()).getProcessors().first(); }
    private void key(int key) { Gdx.input.getInputProcessor().keyDown(key); Gdx.input.getInputProcessor().keyUp(key); }
    private void click(String text) {
        TextButton button = find(stage().getRoot(), text);
        check(button != null && !button.isDisabled(), "Missing/enabled button " + text);
        button.fire(new ChangeListener.ChangeEvent());
    }
    private static TextButton find(Actor actor, String text) {
        if (actor instanceof TextButton button && button.getText().toString().equals(text)) return button;
        if (actor instanceof Group group) for (Actor child : group.getChildren()) { TextButton found = find(child, text); if (found != null) return found; }
        return null;
    }
    @Override public void render() {
        if (failure != null) return;
        try {
            game.render();
            switch (++frames) {
                case 10 -> game.startNewCampaign("mage");
                case 25 -> {
                    check(screen().session().enemies().size() == 6, "Spawn six simultaneously");
                    screen().session().tick(1, Vector2.Zero); capture("e2-room-l");
                    System.setProperty("pyralis.debugHitboxes", "true");
                }
                case 30 -> {
                    capture("e2-hitboxes"); System.clearProperty("pyralis.debugHitboxes");
                    var enemy = screen().session().enemies().getFirst();
                    Vector3 position = screen().camera().camera().project(new Vector3(enemy.getPosition().getX(), enemy.getPosition().getY(), 0));
                    Gdx.input.getInputProcessor().touchDown((int) position.x, Gdx.graphics.getHeight() - (int) position.y, 0, Input.Buttons.LEFT);
                    Gdx.input.getInputProcessor().touchUp((int) position.x, Gdx.graphics.getHeight() - (int) position.y, 0, Input.Buttons.LEFT);
                }
                case 32 -> {
                    selectedBeforeHud = screen().selectedTargetId();
                    Gdx.input.getInputProcessor().touchDown(80, 80, 0, Input.Buttons.LEFT);
                    Gdx.input.getInputProcessor().touchUp(80, 80, 0, Input.Buttons.LEFT);
                }
                case 34 -> check(selectedBeforeHud != null && selectedBeforeHud.equals(screen().selectedTargetId()), "Click leaked through resource HUD");
                case 35 -> {
                    check(screen().selectedTargetId() != null, "Click target from B hitbox");
                    capture("e2-target"); Gdx.input.setCursorPosition(480, 168); key(Input.Keys.Q);
                }
                case 40 -> {
                    check(screen().skillPreview() != null, "Visible skillshot preview"); capture("e2-skillshot");
                    screen().pause(); screen().resume(); pausedTime = screen().session().simulationTime();
                    screen().render(10f); key(Input.Keys.D);
                }
                case 50 -> {
                    check(screen().flow().overlay() == GameplayFlow.Overlay.PAUSE, "Focus resume must wait for player");
                    check(screen().session().simulationTime() == pausedTime, "Pause accumulated simulation time");
                    capture("e2-pause"); key(Input.Keys.ESCAPE);
                }
                case 60 -> {
                    check(!screen().flow().blocksGameplay(), "Resume pause");
                    var player = screen().session().player(); player.getVitals().modifyHp(-35, player.getBaseStats().getMaxHp());
                    WorldPoint origin = new WorldPoint(player.getPosition().getX(), player.getPosition().getY());
                    wallet = screen().session().campaign().getGold();
                    var coin = new RewardVisualEvent("fixture-gold", RewardVisualEvent.Currency.GOLD, 8, origin);
                    check(screen().acceptRewardVisual(coin), "First visual accepted");
                    check(!screen().acceptRewardVisual(coin), "Duplicate reward visual");
                    screen().acceptRewardVisual(new RewardVisualEvent("fixture-soul", RewardVisualEvent.Currency.SOUL, 4, origin));
                }
                case 70 -> { capture("e2-reward-flight"); check(screen().session().campaign().getGold() == wallet, "Visual changed wallet"); }
                case 75 -> screen().session().enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(9999)));
                case 80 -> { check(screen().session().room().getState() == RoomState.PORTAL_READY, "Portal after clear"); moveToPortal(); key(Input.Keys.E); }
                case 85 -> { check(screen().flow().overlay() == GameplayFlow.Overlay.PORTAL, "Portal modal"); capture("e2-portal-r1"); click("Đi tiếp"); }
                case 95 -> {
                    check(screen().session().definition().id().equals("c1_r2"), "Next room ID/map");
                    check(screen().session().player().getVitals().getHp() == 50, "Room change refilled HP");
                    check(screen().session().enemies().size() == 7, "Room2 spawns seven"); capture("e2-room-bars");
                    screen().session().tick(1, Vector2.Zero);
                    screen().session().enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(9999)));
                }
                case 100 -> { check(screen().session().campaign().isShopUnlocked(), "Shop unlock after two rooms"); moveToPortal(); key(Input.Keys.E); }
                case 110 -> { capture("e2-portal-r2"); click("Hủy"); }
                case 115 -> { screen().session().player().receiveDamage(new DamageResult(9999)); deadTime = screen().session().simulationTime(); }
                case 145 -> {
                    check(screen().flow().grayscale() == 1f, "Death grayscale after 0.4 sec");
                    check(screen().session().simulationTime() == deadTime, "Gameplay continued after death");
                    check(screen().session().room().getState() == RoomState.FAILED, "D failed state");
                    capture("e2-defeat"); verifyGrayscale(); key(Input.Keys.W);
                }
                case 150 -> click("Thử lại chương");
                case 160 -> {
                    check(screen().session().definition().id().equals("c1_r1"), "Retry checkpoint room");
                    check(screen().session().player().getVitals().getHp() == 85, "Retry full vitals");
                    check(!screen().session().campaign().isShopUnlocked(), "Retry shop reset");
                    check(screen().activeRewardVisuals() == 0 && screen().skillPreview() == null, "Retry old visuals/aim"); capture("e2-retry");
                }
                case 165 -> game.startNewCampaign("fighter");
                case 175 -> { screen().session().tick(1, Vector2.Zero); Gdx.input.setCursorPosition(480, 320); key(Input.Keys.Q); }
                case 180 -> { check(screen().skillPreview() != null, "Fighter cone preview"); capture("e2-cone"); openBoss(1); }
                case 190, 205, 220 -> screen().session().player().getPosition().setX(14.5f);
                case 195 -> { check(screen().session().enemies().size() == 1, "Only boss entity"); check(screen().session().enemies().getFirst().getHitboxSize() == 1.2f, "Boss bounds"); capture("e2-boss-warden"); openBoss(2); }
                case 210 -> { capture("e2-boss-priest"); openBoss(3); }
                case 225 -> { capture("e2-boss-king"); screen().session().tick(1, Vector2.Zero); screen().session().enemies().getFirst().receiveDamage(new DamageResult(9999)); }
                case 240 -> { check(screen().flow().overlay() == GameplayFlow.Overlay.STORY, "Boss story state"); screen().session().room().onStoryFinished(screen().session().campaign()); }
                case 250 -> { check(screen().flow().overlay() == GameplayFlow.Overlay.VICTORY, "Victory state"); capture("e2-victory"); Gdx.graphics.setWindowedMode(1000, 800); game.startNewCampaign("mage"); }
                case 270 -> { check(Gdx.input.getInputProcessor().touchDown(500, 20, 0, Input.Buttons.LEFT), "Letterbox click consumed"); screen().pause(); }
                case 280 -> { capture("e2-resize"); System.out.println("E2 desktop smoke PASSED: maps/sprites, real HUD, target/preview, pause/focus, portal/R2, grayscale/retry, reward visuals, bosses, resize."); Gdx.app.exit(); }
                default -> { if (frames > 500) throw new IllegalStateException("Smoke timeout"); }
            }
        } catch (Throwable error) { failure = error; error.printStackTrace(); Gdx.app.exit(); }
    }
    private void moveToPortal() {
        var portal = screen().session().portals().getActivePortalHandle();
        screen().session().player().getPosition().setX(portal.x()); screen().session().player().getPosition().setY(portal.y());
    }
    private void openBoss(int chapter) {
        var campaign = screen().session().campaign(); var checkpoint = campaign.getCheckpointSnapshot();
        checkpoint.chapterId = "chapter_" + chapter; checkpoint.entryRoomId = "c" + chapter + "_r4";
        campaign.restoreFromCheckpoint(checkpoint); game.openRoom(campaign, null);
    }
    private static void check(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static void capture(String name) {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"), name + ".png").toString()), pixels, 6, true); }
        finally { pixels.dispose(); }
    }
    private static void verifyGrayscale() {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, 1280, 720);
        try {
            int world = pixels.getPixel(80, 300); int r = world >>> 24, g = world >>> 16 & 255, b = world >>> 8 & 255;
            check(Math.abs(r - g) <= 1 && Math.abs(g - b) <= 1, "World is not grayscale");
            int colored = 0;
            for (int x = 1070; x < 1210; x++) for (int y = 25; y < 110; y++) {
                int p = pixels.getPixel(x, y); int red = p >>> 24, green = p >>> 16 & 255, blue = p >>> 8 & 255;
                if (Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) > 8) colored++;
            }
            check(colored > 10, "UI was also grayscaled");
        } finally { pixels.dispose(); }
    }
    @Override public void dispose() { game.dispose(); if (failure != null) throw new IllegalStateException("E2 smoke failed", failure); }
}
