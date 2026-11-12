package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.combat.ConeSlashSkill;
import io.github.pyralis.combat.LegacySkillPreviewAdapter;
import io.github.pyralis.combat.ProjectileSkill;
import io.github.pyralis.combat.Skill;
import io.github.pyralis.combat.SkillPreviewSnapshot;
import io.github.pyralis.combat.Targeting;
import io.github.pyralis.input.GameAction;
import io.github.pyralis.input.LibGdxInputAdapter;
import io.github.pyralis.input.PointerPress;
import io.github.pyralis.input.ViewportInputGate;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.progression.RoomState;
import io.github.pyralis.world.TiledRoom;
import io.github.pyralis.world.TiledRoomLoader;
import io.github.pyralis.world.WorldPoint;
import java.util.List;

/** E2 room view and shared B/C/D state; combat execution awaits B #2. */
public final class GameScreen implements Screen {
    private final PyralisGame game;
    private final CameraRig camera = new CameraRig();
    private final GameplayFlow flow = new GameplayFlow();
    private final FixedStepClock clock = new FixedStepClock();
    private final LibGdxInputAdapter input = new LibGdxInputAdapter();
    private final TiledRoom map;
    private final RoomPlaySession session;
    private final RoomWorldRenderer renderer;
    private final GameplayHud hud;
    private final GameplayOverlays overlays;
    private final ViewportInputGate inputGate;
    private final InputMultiplexer processor;
    private final Skill skill;
    private io.github.pyralis.economy.ShopService shopService;
    private ShopView shopView;
    private boolean storySaveAttempted;
    private Long target;
    private boolean aiming;
    private SkillPreviewSnapshot preview;
    private Vector2 movement = new Vector2();

    public GameScreen(PyralisGame game, CampaignSession campaign) { this(game, campaign, null); }
    public GameScreen(PyralisGame game, CampaignSession campaign, VitalsDto entryVitals) {
        this.game = game;
        var definition = RoomCatalog.room(campaign.getCurrentRoomId());
        if (!definition.chapterId().equals(campaign.getCurrentChapterId())) throw new IllegalArgumentException("Room/chapter mismatch");
        map = new TiledRoomLoader(GameAssetDirectory.locate()).load(definition.mapPath());
        try { session = new RoomPlaySession(campaign, definition, map.geometry(), entryVitals); }
        catch (RuntimeException error) { map.close(); throw error; }
        renderer = new RoomWorldRenderer();
        camera.setMapBounds(map.widthTiles(), map.heightTiles()); follow();
        skill = "mage".equals(campaign.getCharacterId()) ? new ProjectileSkill(session.player()) : new ConeSlashSkill(session.player());
        hud = new GameplayHud(game, session, this::onEscape, this::toggleAim);
        overlays = new GameplayOverlays(game, hud.stage(), session, flow, this::clearInput,
                () -> showOverlay(GameplayFlow.Overlay.NONE), this::retry, this::nextRoom, this::openShop, this::finishStory);
        inputGate = new ViewportInputGate(camera.viewport(), flow::blocksGameplay, () -> Gdx.graphics.getHeight(), hud::blocksPointer);
        processor = new InputMultiplexer(hud.stage(), inputGate, input);
    }
    @Override public void show() { Gdx.input.setInputProcessor(processor); }
    @Override public void render(float delta) {
        syncState();
        var frame = input.captureFrame();
        if (!flow.blocksGameplay()) {
            if (frame.actions().contains(GameAction.TOGGLE_SKILL_AIM)) toggleAim();
            if (!frame.secondaryPresses().isEmpty()) { aiming = false; preview = null; }
            movement = frame.movementDirection();
            clock.advance(delta, false, () -> { session.tick(FixedStepClock.STEP, movement); syncState(); });
            follow();
            for (PointerPress click : frame.primaryPresses()) {
                if (!inputGate.contains(click.screenX(), click.screenY()) || flow.blocksGameplay()) continue;
                WorldPoint point = camera.screenToWorld(click);
                if (!aiming && session.room().getState() == RoomState.ACTIVE) {
                    List<CombatEntity> enemies = session.enemies().stream().filter(entity -> entity.isAlive()).map(entity -> (CombatEntity) entity).toList();
                    var selected = Targeting.getTargetAtPosition(new Position(point.x(), point.y()), enemies);
                    target = selected == null ? null : selected.getId();
                }
            }
            if (frame.actions().contains(GameAction.INTERACT) && session.portals().canInteract(
                    session.player().getPosition().getX(), session.player().getPosition().getY())) showOverlay(GameplayFlow.Overlay.PORTAL);
        } else { clock.advance(delta, true, () -> {}); movement.setZero(); }
        if (aiming && !flow.blocksGameplay() && inputGate.contains(Gdx.input.getX(), Gdx.input.getY())) {
            preview = LegacySkillPreviewAdapter.read(skill, session.player(), camera.screenToWorld(
                    new PointerPress(Gdx.input.getX(), Gdx.input.getY())), session.simulationTime(), map.collisionWorld());
        } else preview = null;
        for (var reward : session.room().drainRewardEvents()) {
            var origin = session.enemies().stream().filter(enemy -> enemy.getId() == reward.entityId())
                    .findFirst().map(enemy -> new WorldPoint(enemy.getPosition().getX(), enemy.getPosition().getY()))
                    .orElse(session.geometry().portalSpawn());
            if (reward.gold() > 0) acceptRewardVisual(new RewardVisualEvent(reward.id() + ":gold", RewardVisualEvent.Currency.GOLD, reward.gold(), origin));
            if (reward.souls() > 0) acceptRewardVisual(new RewardVisualEvent(reward.id() + ":soul", RewardVisualEvent.Currency.SOUL, reward.souls(), origin));
        }
        flow.advancePresentation(delta);
        renderer.render(map, camera, session, flow.grayscale(), !movement.isZero()
                && !flow.blocksGameplay() && session.room().getState() != RoomState.LOADING, movement.x, target, preview);
        hud.update(session, target, aiming); overlays.sync(); hud.render(delta);
    }
    private void syncState() {
        if (session.player().getVitals().isDead()) {
            session.tick(0, Vector2.Zero); showOverlay(GameplayFlow.Overlay.FAILURE); return;
        }
        switch (session.room().getState()) {
            case STORY -> {
                if (!storySaveAttempted) {
                    storySaveAttempted = true;
                    var saved = new io.github.pyralis.progression.CampaignTransactions(game.saves()).saveStory(session.campaign());
                    if (!saved.success()) Gdx.app.error("Story", saved.messageVi());
                }
                showOverlay(GameplayFlow.Overlay.STORY);
            }
            case VICTORY -> showOverlay(GameplayFlow.Overlay.VICTORY);
            default -> { }
        }
    }
    private void follow() { camera.follow(new WorldPoint(session.player().getPosition().getX(), session.player().getPosition().getY())); }
    private void onEscape() {
        if (aiming) { aiming = false; preview = null; return; }
        if (flow.overlay() == GameplayFlow.Overlay.NONE) showOverlay(GameplayFlow.Overlay.PAUSE);
        else if (flow.overlay() == GameplayFlow.Overlay.PAUSE || flow.overlay() == GameplayFlow.Overlay.PORTAL) showOverlay(GameplayFlow.Overlay.NONE);
    }
    private void toggleAim() { if (!flow.blocksGameplay() && session.room().getState() == RoomState.ACTIVE) aiming = !aiming; }
    private void showOverlay(GameplayFlow.Overlay next) {
        if (flow.overlay() == next) return;
        flow.show(next); clearInput();
    }
    private void clearInput() { input.clear(); clock.clear(); aiming = false; preview = null; target = null; movement.setZero(); }
    private void retry() { clearInput(); game.retryChapter(session.campaign()); }
    private io.github.pyralis.progression.TransitionContext portalContext(boolean viaShop) {
        var handle = session.portals().getActivePortalHandle();
        if (handle == null) return null;
        return new io.github.pyralis.progression.TransitionContext(session.campaign().getCampaignId(), handle.roomId(),
                handle.sourceChapterId(), handle.nextRoomId(), handle.destinationChapterId(), viaShop);
    }
    private void openShop() {
        var context = portalContext(true);
        if (context == null) return;
        shopService = new io.github.pyralis.economy.ShopService(session.campaign(), session.room(), context);
        if (!shopService.open()) return;
        showOverlay(GameplayFlow.Overlay.SHOP); overlays.sync();
        shopView = new ShopView(game, hud.stage(), session.campaign(), shopService, this::refreshEquipment,
                this::nextRoom, () -> showOverlay(GameplayFlow.Overlay.PORTAL));
        shopView.show();
    }
    private void refreshEquipment() {
        var campaign = session.campaign(); var equipment = session.player().getEquipment();
        equipment.equipWeapon(campaign.getWeaponAttackBonus(), campaign.getWeaponAttackSpeedBonus());
        equipment.equipArmor(campaign.getArmorPhysicalBonus(), campaign.getArmorMagicBonus());
    }
    private void nextRoom() {
        var context = flow.overlay() == GameplayFlow.Overlay.SHOP && shopService != null ? shopService.context() : portalContext(false);
        if (context == null) return;
        var result = new io.github.pyralis.progression.CampaignTransactions(game.saves()).advance(session.campaign(), session.room(), context);
        if (!result.success()) { errorDialog(result.messageVi()); return; }
        if (shopView != null) shopView.hide();
        session.portals().releaseActivePortal();
        clearInput(); game.openRoom(session.campaign(), context.isCrossChapter() ? null : session.currentVitals());
    }
    private void finishStory() {
        var transactions = new io.github.pyralis.progression.CampaignTransactions(game.saves());
        var saved = transactions.saveStory(session.campaign());
        if (!saved.success()) { errorDialog(saved.messageVi()); return; }
        if (session.definition().isFinalBossRoom()) {
            var result = transactions.finishVictory(session.campaign(), session.room());
            if (!result.success()) { errorDialog(result.messageVi()); return; }
            showOverlay(GameplayFlow.Overlay.VICTORY);
        } else {
            session.room().onStoryFinished(session.campaign());
            session.tick(0, Vector2.Zero); showOverlay(GameplayFlow.Overlay.NONE);
        }
    }
    private void errorDialog(String message) {
        overlays.refresh(); overlays.sync();
        var dialog = new com.badlogic.gdx.scenes.scene2d.ui.Dialog("Chưa thể hoàn tất", game.skin()) {
            @Override public void hide() { super.hide(null); }
        };
        dialog.padTop(38); dialog.text(message); dialog.getContentTable().pad(24); dialog.button("Đóng"); dialog.show(hud.stage(), null);
    }
    public RoomPlaySession session() { return session; }
    public GameplayFlow flow() { return flow; }
    public CameraRig camera() { return camera; }
    public boolean acceptRewardVisual(RewardVisualEvent event) { return hud.showReward(event, camera); }
    public int activeRewardVisuals() { return hud.activeRewards(); }
    public SkillPreviewSnapshot skillPreview() { return preview; }
    public Long selectedTargetId() { return target; }
    @Override public void resize(int width, int height) { camera.resize(width, height); hud.stage().getViewport().update(width, height, true); }
    @Override public void pause() { if (!flow.blocksGameplay()) showOverlay(GameplayFlow.Overlay.PAUSE); clearInput(); }
    @Override public void resume() { clearInput(); }
    @Override public void hide() { clearInput(); if (Gdx.input.getInputProcessor() == processor) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { hud.close(); renderer.close(); session.close(); map.close(); }
}
