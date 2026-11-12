import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Stage;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.presentation.CharacterSelectScreen;
import io.github.pyralis.presentation.ClassStatsScreen;
import io.github.pyralis.presentation.GameScreen;
import io.github.pyralis.presentation.MainMenuScreen;
import java.nio.file.Path;

/** Hidden-window integration check using an isolated save directory supplied by preview-e1.ps1. */
public final class E1DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frames;
    private Throwable failure;

    public static void main(String[] args) {
        if (System.getProperty("pyralis.saveDir") == null) throw new IllegalStateException("Isolated save directory required");
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Pyralis E1 integration check");
        config.setWindowedMode(1280, 720);
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.useVsync(false);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new E1DesktopSmoke(), config);
    }

    @Override public void create() { game.create(); }
    @Override public void resize(int width, int height) { game.resize(width, height); }

    @Override public void render() {
        if (failure != null) return;
        try {
            game.render();
            switch (++frames) {
                case 10 -> {
                    check(game.getScreen() instanceof MainMenuScreen, "Initial menu");
                    check(Gdx.input.getInputProcessor() instanceof Stage, "Menu input");
                    check(!game.canContinue(), "New profile must not have Continue");
                    for (char glyph : "°—độỹ".toCharArray()) {
                        check(game.skin().getFont("default-font").getData().hasGlyph(glyph), "Missing body glyph " + glyph);
                    }
                    capture("e1-menu");
                    game.showCharacterSelect("");
                }
                case 25 -> {
                    check(game.getScreen() instanceof CharacterSelectScreen, "Class selection");
                    capture("e1-class-select");
                    game.startNewCampaign("mage");
                }
                case 40 -> {
                    check(game.getScreen() instanceof GameScreen, "Mage session");
                    check("mage".equals(game.loadSaveData().checkpoint.characterId), "Mage checkpoint");
                    check("armor_bronze".equals(game.loadSaveData().checkpoint.armorId), "Bronze armor");
                    capture("e1-session");
                    game.showMainMenu("");
                }
                case 55 -> {
                    check(Gdx.input.getInputProcessor() instanceof Stage, "Old GameScreen disposal cleared new menu input");
                    check(game.canContinue(), "Continue after new campaign");
                    capture("e1-continue");
                    game.showClassStats("fighter");
                }
                case 70 -> {
                    check(game.getScreen() instanceof ClassStatsScreen, "Stats screen");
                    check("mage".equals(game.loadSaveData().checkpoint.characterId), "Viewing fighter changed Continue class");
                    capture("e1-class-stats");
                    game.showMainMenu("");
                }
                case 85 -> game.continueCampaign();
                case 100 -> {
                    check(game.getScreen() instanceof GameScreen, "Continue session");
                    game.showCharacterSelect("");
                }
                case 115 -> game.startNewCampaign("fighter");
                case 130 -> {
                    check(game.getScreen() instanceof GameScreen, "Fighter session");
                    check("fighter".equals(game.loadSaveData().checkpoint.characterId), "Fighter checkpoint");
                    Gdx.graphics.setWindowedMode(960, 540);
                    game.showClassStats("mage");
                }
                case 150 -> {
                    check(game.getScreen() instanceof ClassStatsScreen, "Resized stats");
                    check(Gdx.input.getInputProcessor() instanceof Stage, "Input after repeated navigation");
                    capture("e1-stats-small");
                    System.out.println("E1 desktop smoke PASSED: new/continue, both classes, shared Skin, input lifecycle, glyphs, resize.");
                    Gdx.app.exit();
                }
                default -> { if (frames > 300) throw new IllegalStateException("Smoke timeout"); }
            }
        } catch (Throwable error) {
            failure = error;
            error.printStackTrace();
            Gdx.app.exit();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void capture(String name) {
        Path output = Path.of(System.getProperty("pyralis.smokeOutput"), name + ".png");
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0,
                Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.absolute(output.toString()), pixels, 6, true); }
        finally { pixels.dispose(); }
    }

    @Override public void dispose() {
        game.dispose();
        if (failure != null) throw new IllegalStateException("E1 smoke failed", failure);
    }
}
