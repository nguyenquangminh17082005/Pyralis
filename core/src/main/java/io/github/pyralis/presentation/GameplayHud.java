package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.combat.CombatHitEvent;
import io.github.pyralis.combat.SkillDefinition;
import io.github.pyralis.model.EnemyRole;
import io.github.pyralis.progression.RoomPlaySession;

/** Reads the shared session/model; unavailable Soul/cooldown fields are displayed as unknown. */
final class GameplayHud implements AutoCloseable {
    private final Stage stage = new Stage(new FitViewport(1280, 720));
    private final BitmapFont damageFont;
    private final DamageNumberRenderer damageNumbers = new DamageNumberRenderer();
    private final ProgressBar[] bars = new ProgressBar[3];
    private final Label[] values = new Label[3];
    private final Label gold, soul, location, target, equipment, skill, bossName;
    private final ProgressBar bossBar;
    private final Table bossPanel;
    private final RewardFlights rewards;
    private final Label actionFeedback, mobility;
    private float feedbackSeconds;

    GameplayHud(PyralisGame game, RoomPlaySession session, Runnable pause, Runnable aim) {
        var skin = game.skin();
        damageFont = skin.get("default", Label.LabelStyle.class).font;
        actionFeedback = new Label("", skin, "small");
        place(actionFeedback, 370, 566, 530, 26);
        UiAudio.install(stage, game.audio()); rewards = new RewardFlights(stage, skin);
        Table vitals = panel(game, 16, 582, 330, 122);
        String[] styles = {"hp", "mp", "stamina"};
        for (int i = 0; i < 3; i++) {
            bars[i] = new ProgressBar(0, 1, 0.001f, false, skin, styles[i]);
            values[i] = new Label("", skin, "small");
            vitals.add(new Image(skin.getDrawable("icon-" + styles[i]))).size(22).padRight(6);
            vitals.add(bars[i]).width(170).height(18).padRight(8);
            vitals.add(values[i]).width(95).row();
        }
        location = new Label("", skin, "small"); place(location, 370, 681, 550, 26);
        target = new Label("", skin, "small"); place(target, 370, 652, 550, 26);
        Table wallet = panel(game, 1060, 602, 204, 102);
        gold = new Label("0", skin, "gold"); soul = new Label("—", skin, "small");
        wallet.add(new Image(skin.getDrawable("icon-gold"))).size(26); wallet.add(gold).width(130).padLeft(8).row();
        wallet.add(new Image(skin.getDrawable("icon-soul"))).size(26); wallet.add(soul).width(130).padLeft(8).row();
        Table gear = panel(game, 16, 16, 440, 66);
        equipment = new Label("", skin, "small"); gear.add(equipment).left();
        Table movementPanel = panel(game, 470, 16, 440, 66);
        mobility = new Label("", skin, "small"); movementPanel.add(mobility).left();
        Table skills = panel(game, 925, 16, 339, 86);
        skills.add(new Image(skin.getDrawable("mage".equals(session.campaign().getCharacterId())
                ? "icon-skill-primordial-flame" : "icon-skill-ash-cleave"))).size(44).padRight(8);
        skill = new Label("CD: —", skin, "small"); skill.setWrap(true); skills.add(skill).width(120);
        TextButton aimButton = new TextButton("Q · Ngắm", skin, "small");
        aimButton.addListener(action(aim)); skills.add(aimButton).width(110).height(40);
        TextButton pauseButton = new TextButton("Esc · Tạm dừng", skin, "small");
        pauseButton.addListener(action(pause)); place(pauseButton, 1080, 545, 184, 42);
        bossPanel = panel(game, 370, 594, 675, 72);
        bossName = new Label("", skin, "small"); bossBar = new ProgressBar(0, 1, 0.001f, false, skin, "boss");
        bossPanel.add(bossName).row(); bossPanel.add(bossBar).width(630).height(20);
        stage.addListener(new InputListener() {
            @Override public boolean keyDown(InputEvent event, int keycode) {
                if (keycode != Input.Keys.ESCAPE) return false;
                pause.run(); return true;
            }
        });
    }

    void onCombatHit(CombatHitEvent hit, long playerId) {
        damageNumbers.onHit(hit, playerId);
    }

    void renderDamageNumbers(CameraRig camera, RoomPlaySession session, float delta, boolean paused) {
        damageNumbers.render(stage, damageFont, camera, session.room().getRoomInstanceId(), delta, paused);
    }

    void update(RoomPlaySession session, Long selectedTarget, boolean aiming) {
        var player = session.player(); var stats = player.getBaseStats(); var vitals = player.getVitals();
        int[] current = {vitals.getHp(), vitals.getMana(), vitals.getStamina()};
        int[] max = {stats.getMaxHp(), stats.getMaxMana(), stats.getMaxSta()};
        for (int i = 0; i < 3; i++) { bars[i].setValue(max[i] <= 0 ? 0 : (float) current[i] / max[i]); values[i].setText(current[i] + " / " + max[i]); }
        var campaign = session.campaign(); gold.setText(Integer.toString(campaign.getGold()));
        soul.setText(campaign.getProfileSnapshot().soulBalance + " (+" + campaign.getSoulsEarnedInChapter() + " tạm)");
        location.setText("Chương " + campaign.getCurrentChapterId().replace("chapter_", "")
                + " · Phòng " + session.definition().id().substring(4) + " · Địch còn: " + session.room().getRemainingEnemyCount());
        target.setText(session.enemies().stream().filter(entity -> selectedTarget != null && entity.getId() == selectedTarget && entity.isAlive())
                .findFirst().map(entity -> entity.getName() + "  " + entity.getHp() + "/" + entity.getMaxHp()).orElse(""));
        equipment.setText("1: HP ×" + campaign.getHpPotions() + "   2: MP ×" + campaign.getManaPotions()
                + "\n" + itemName(campaign.getWeaponId()) + " · " + itemName(campaign.getArmorId()));
        var combat = session.combat();
        int dashCost = combat.dashStaminaCost();
        mobility.setText((combat.isDashing() ? "Space · Đang lướt" : combat.dashRemaining() > 0
                ? String.format(java.util.Locale.ROOT, "Space · Hồi %.1fs", combat.dashRemaining())
                : vitals.getStamina() < dashCost ? "Space · Thiếu stamina" : "Space · Lướt (" + dashCost + " stamina)")
                + (combat.potionRemaining() > 0 ? String.format(java.util.Locale.ROOT, "\nBình · Hồi %.1fs", combat.potionRemaining()) : "\nBình · Hồi chung 1 giây"));
        int skillMana = "mage".equals(campaign.getCharacterId())
                ? SkillDefinition.PRIMORDIAL_FLAME.mana : SkillDefinition.ASH_CLEAVE.mana;
        float cooldown = session.combat().skillRemaining();
        skill.setText(aiming ? (session.combat().skillReady() ? "Ngắm · " + skillMana + " MP\nHủy: phải" :
                cooldown > 0 ? String.format(java.util.Locale.ROOT, "Ngắm · %.1fs\nHủy: phải", cooldown) : "Thiếu mana (" + skillMana + ")\nHủy: phải") :
                cooldown > 0 ? String.format(java.util.Locale.ROOT, "CD: %.1fs\n%d MP", cooldown, skillMana)
                : combat.isDashing() ? "Đang lướt"
                : session.combat().skillReady() ? "Q: Sẵn sàng\n" + skillMana + " MP"
                : "Thiếu mana\n(" + skillMana + " MP)");
        var boss = session.enemies().stream().filter(entity -> entity.getRole() == EnemyRole.BOSS).findFirst();
        bossPanel.setVisible(boss.isPresent()); target.setVisible(boss.isEmpty());
        boss.ifPresent(entity -> { var state = session.combat().enemyStates().stream().filter(view -> view.entityId() == entity.getId()).findFirst();
            bossName.setText(entity.getName() + " · " + entity.getHp() + "/" + entity.getMaxHp() + state.map(view -> " · Phase " + (view.phase2()?2:1) + " · " + view.pattern()
                    + (view.state().equals("TELEGRAPH")?" · Báo đòn":"")).orElse("")); bossBar.setValue((float) entity.getHp() / entity.getMaxHp()); });
    }
    void reportAction(io.github.pyralis.combat.ActionResult result) {
        actionFeedback.setText(switch (result) {
            case SUCCESS -> "";
            case OUT_OF_RANGE -> "Mục tiêu ngoài tầm đánh";
            case BLOCKED -> "Không thể thực hiện: kiểm tra mục tiêu hoặc tường chắn";
            case ON_COOLDOWN -> "Chưa hồi đòn hoặc kỹ năng";
            case NOT_ENOUGH_MANA -> "Không đủ mana";
            case NOT_ENOUGH_STAMINA -> "Không đủ stamina để lướt";
        });
        feedbackSeconds = 1.6f;
    }
    void setSoulSnapshot(int saved, int pending) { soul.setText(saved + " ( +" + pending + " )"); }
    private static String itemName(String id) {
        if (id == null) return "—";
        String[] parts = id.split("_");
        if (parts.length != 2) return "Trang bị cũ";
        String type = switch (parts[0]) { case "sword" -> "Kiếm"; case "staff" -> "Trượng"; case "armor" -> "Giáp"; default -> "Trang bị"; };
        String tier = switch (parts[1]) { case "bronze" -> "Đồng"; case "silver" -> "Bạc"; case "gold" -> "Vàng"; case "diamond" -> "Kim cương"; default -> ""; };
        return type + " " + tier;
    }
    boolean showReward(RewardVisualEvent event, CameraRig camera) {
        Vector3 screen = camera.camera().project(new Vector3(event.origin().x(), event.origin().y(), 0),
                camera.viewport().getScreenX(), camera.viewport().getScreenY(), camera.viewport().getScreenWidth(), camera.viewport().getScreenHeight());
        Vector2 ui = stage.screenToStageCoordinates(new Vector2(screen.x, Gdx.graphics.getHeight() - screen.y));
        return rewards.show(event, ui.x, ui.y, 1110, event.currency() == RewardVisualEvent.Currency.GOLD ? 666 : 632);
    }
    private Table panel(PyralisGame game, float x, float y, float width, float height) {
        Table panel = new Table(game.skin()); panel.setBackground(game.skin().getDrawable("panel"));
        panel.setTouchable(Touchable.enabled); panel.pad(10); place(panel, x, y, width, height); return panel;
    }
    private void place(Actor actor, float x, float y, float width, float height) { actor.setBounds(x, y, width, height); stage.addActor(actor); }
    private static ChangeListener action(Runnable runnable) { return new ChangeListener() {
        @Override public void changed(ChangeEvent event, Actor actor) { runnable.run(); }
    }; }
    Stage stage() { return stage; }
    boolean blocksPointer(int x, int y) {
        Vector2 point = stage.screenToStageCoordinates(new Vector2(x, y));
        Actor hit = stage.hit(point.x, point.y, true);
        return hit != null && hit != stage.getRoot();
    }
    int activeRewards() { return rewards.activeCount(); }
    void render(float delta) {
        feedbackSeconds -= Math.max(0, delta);
        if (feedbackSeconds <= 0) actionFeedback.setText("");
        stage.getViewport().apply(); stage.act(Math.min(delta, 0.05f)); stage.draw(); }
    @Override public void close() { damageNumbers.clear(); stage.dispose(); }
}