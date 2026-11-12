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
public final class E3DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game = new PyralisGame();
    private int frame, goldBefore;
    private float frozenTime;
    private Throwable failure;
    public static void main(String[] args) {
        if (System.getProperty("pyralis.saveDir") == null) throw new IllegalStateException("Isolated save required");
        var config = new Lwjgl3ApplicationConfiguration(); config.setWindowedMode(1280, 720);
        config.setInitialVisible(false); config.disableAudio(true); config.useVsync(false); config.setForegroundFPS(60);
        new Lwjgl3Application(new E3DesktopSmoke(), config);
    }
    @Override public void create() {
        game.create(); var profile = new ProfileDto(); profile.soulBalance = 200;
        check(game.saves().saveCheckpoint(profile, null).success(), "Seed isolated profile"); game.showClassStats("mage");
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
                case 10 -> { capture("e3-upgrades-mage"); java.nio.file.Files.createDirectory(Path.of(System.getProperty("pyralis.saveDir"), "save.json.tmp")); named("upgrade-HP"); }
                case 12 -> { check(game.loadSaveData().profile.soulBalance == 200, "Failed UI save spent Soul"); check(game.loadSaveData().profile.upgrades.get("mage").hp == 0, "Failed UI save raised rank"); capture("e3-upgrade-save-failed"); java.nio.file.Files.delete(Path.of(System.getProperty("pyralis.saveDir"), "save.json.tmp")); }
                case 13 -> named("upgrade-HP");
                case 15 -> { check(game.loadSaveData().profile.soulBalance == 190, "Upgrade debit"); check(game.loadSaveData().profile.upgrades.get("mage").hp == 1, "Mage rank"); click("Đấu sĩ"); }
                case 20 -> { named("upgrade-POWER"); }
                case 25 -> { check(game.loadSaveData().profile.soulBalance == 180, "Separate class purchase"); capture("e3-upgrades-fighter"); game.startNewCampaign("mage"); }
                case 40 -> { check(screen().session().player().getVitals().getHp() == 90, "Meta new HP"); clearRoom(); }
                case 45 -> { check(screen().activeRewardVisuals() > 0, "Authoritative reward flights"); capture("e3-rewards"); portal(); }
                case 50 -> click("Đi tiếp");
                case 60 -> { check(screen().session().definition().id().equals("c1_r2"), "Room2"); clearRoom(); screen().session().campaign().creditReward("native-ui-budget", 1000, 0); }
                case 65 -> portal();
                case 70 -> click("Cửa hàng");
                case 75 -> {
                    check(screen().flow().overlay() == GameplayFlow.Overlay.SHOP, "Shop blocks gameplay");
                    for (var item : io.github.pyralis.economy.EconomyData.catalog().shopItems("mage")) check(find(stage().getRoot(), "buy-" + item.id(), true) != null, "Missing card");
                    check(find(stage().getRoot(), "buy-sword_silver", true) == null, "Wrong class visible");
                    frozenTime = screen().session().simulationTime(); capture("e3-shop-mage"); named("buy-staff_silver");
                }
                case 80 -> { capture("e3-shop-confirm"); goldBefore = screen().session().campaign().getGold(); click("Đồng ý"); }
                case 85 -> {
                    check(screen().session().simulationTime() == frozenTime, "Shop advanced gameplay");
                    check(screen().session().campaign().getGold() == goldBefore - 180, "Shop debit");
                    check(screen().session().player().getEffectiveStats().getTotalAttackPower() == 20, "Replace weapon modifier");
                    capture("e3-shop-purchased"); named("buy-hp_potion");
                }
                case 90 -> { check(screen().session().campaign().getHpPotions() == 3, "Potion cap"); check(screen().session().campaign().getShopStock().get("hp_potion") == 3, "Potion stock"); click("Về cổng"); }
                case 95 -> click("Cửa hàng");
                case 100 -> { check(screen().session().campaign().getShopStock().get("hp_potion") == 3, "Reopen stock"); click("Đi tiếp"); }
                case 110 -> { check(screen().session().definition().id().equals("c1_r3"), "Room3"); clearRoom(); }
                case 115 -> portal();
                case 120 -> click("Đi tiếp");
                case 130 -> { check(screen().session().definition().id().equals("c1_r4"), "Boss room"); clearRoom(); }
                case 135 -> { check(game.loadSaveData().profile.soulBalance == 180, "Story must not bank"); check(screen().session().campaign().getSoulsEarnedInChapter() == 30, "30 pending Soul"); click("Tiếp tục"); }
                case 140 -> portal();
                case 145 -> click("Cửa hàng");
                case 150 -> { capture("e3-shop-after-boss"); named("buy-armor_silver"); }
                case 155 -> click("Đồng ý");
                case 160 -> click("Đi tiếp");
                case 170 -> {
                    check(screen().session().definition().id().equals("c2_r1"), "Chapter2 map");
                    check(game.loadSaveData().profile.soulBalance == 210, "Bank exact 30");
                    check(screen().session().campaign().getSoulsEarnedInChapter() == 0, "Clear pending after bank");
                    check(game.loadSaveData().checkpoint.armorId.equals("armor_silver"), "Source shop in new checkpoint");
                    check(!screen().session().campaign().isShopUnlocked(), "New chapter lock"); capture("e3-chapter2-banked");
                    screen().session().campaign().creditReward("native-death-pending", 8, 5);
                    screen().session().player().receiveDamage(new DamageResult(99999));
                }
                case 205 -> { capture("e3-death-pending"); click("Thử lại chương"); }
                case 215 -> {
                    check(screen().session().campaign().getSoulsEarnedInChapter() == 0, "Retry pending discard");
                    check(screen().session().campaign().getProfileSnapshot().soulBalance == 210, "Saved Soul preserved");
                    check(screen().session().player().getVitals().getHp() == 90, "Meta persists Retry");
                    check(screen().session().campaign().getArmorId().equals("armor_silver"), "Checkpoint gear persists"); game.showClassStats("mage");
                }
                case 225 -> { capture("e3-upgrades-banked"); Gdx.graphics.setWindowedMode(1000, 800); }
                case 235 -> { capture("e3-upgrades-resize"); Gdx.graphics.setWindowedMode(1280, 720); game.startNewCampaign("fighter"); }
                case 245 -> clearRoom();
                case 250 -> portal();
                case 255 -> click("Đi tiếp");
                case 265 -> { clearRoom(); screen().session().campaign().creditReward("native-fighter-shop-budget", 1000, 0); }
                case 270 -> portal();
                case 275 -> click("Cửa hàng");
                case 280 -> { capture("e3-shop-fighter"); check(find(stage().getRoot(), "buy-sword_diamond", true) != null, "Fighter weapon cards"); check(find(stage().getRoot(), "buy-staff_silver", true) == null, "Mage gear in fighter shop"); Gdx.graphics.setWindowedMode(1000, 800); }
                case 285 -> { capture("e3-shop-resize"); System.out.println("E3 native smoke PASSED: class upgrades, 8-card shop, confirmation, real transactions, stock, rewards, source chapter shop, atomic Soul bank, death/retry, resize. Combat damage/extra budget are isolated fixtures."); Gdx.app.exit(); }
                default -> { if (frame > 450) throw new IllegalStateException("Timeout"); }
            }
        } catch (Throwable error) { failure = error; error.printStackTrace(); Gdx.app.exit(); }
    }
    private static void capture(String name) {
        Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        try { PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"), name + ".png").toString()), pixels, 6, true); }
        finally { pixels.dispose(); }
    }
    private static void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    @Override public void dispose() { game.dispose(); if (failure != null) throw new IllegalStateException("E3 smoke failed", failure); }
}
