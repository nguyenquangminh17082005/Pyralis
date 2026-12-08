package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.assets.GameAssetDirectory;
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

/** Room view: input requests go through the room-owned combat executor. */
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
    private io.github.pyralis.economy.ShopService shopService;
    private ShopView shopView;
    private final BossStoryController stories;
    private final io.github.pyralis.audio.RoomAudioBridge sound;
    private Long target;
    private boolean aiming;
    private float animationTime;
    private SkillPreviewSnapshot preview;
    private Vector2 movement = new Vector2();

    public GameScreen(PyralisGame game, CampaignSession campaign) { this(game, campaign, null); }
    public GameScreen(PyralisGame game, CampaignSession campaign, VitalsDto entryVitals) {
        this(game, campaign, entryVitals, null);
    }
    public GameScreen(PyralisGame game, CampaignSession campaign, VitalsDto entryVitals,
                      io.github.pyralis.combat.CombatCarryover entryCombat) {
        this.game = game;
        var definition = RoomCatalog.room(campaign.getCurrentRoomId());
        if (!definition.chapterId().equals(campaign.getCurrentChapterId())) throw new IllegalArgumentException("Room/chapter mismatch");
        map = new TiledRoomLoader(GameAssetDirectory.locate()).load(
                definition.mapPath(),
                RoomCatalog.chapterNumber(definition.chapterId()));
        try { session = new RoomPlaySession(campaign, definition, map.geometry(), entryVitals, entryCombat,
                new io.github.pyralis.world.CollisionNavigationAdapter(map.collisionWorld(),map.widthTiles(),map.heightTiles())); }
        catch (RuntimeException error) { map.close(); throw error; }
        renderer = new RoomWorldRenderer();
        sound = new io.github.pyralis.audio.RoomAudioBridge(session, game.audio());
        session.setHazardTriggerSink(new io.github.pyralis.controller.HazardTriggerSink() {
            @Override
            public void onWarningStarted(io.github.pyralis.world.HazardZone zone, int cycleNumber,
                                         float warningDuration, float eventTime) {
                sound.hazardWarning(zone.id(), cycleNumber);
            }

            @Override
            public void onActiveStarted(io.github.pyralis.world.HazardZone zone, int cycleNumber,
                                        long attackId, float activeDuration, int rawDamage,
                                        io.github.pyralis.combat.DamageType damageType, float eventTime) {
                sound.hazardActive(zone.id(), cycleNumber);
            }
        });
        camera.setMapBounds(map.widthTiles(), map.heightTiles()); follow();
        hud = new GameplayHud(game, session, this::onEscape, this::toggleAim);
        session.combat().setAudioEventListener(this::acceptCombatAudio);
        session.combat().addHitEventListener(hit -> {
            hud.onCombatHit(hit, session.player().getId());
            if (hit.targetId() != session.player().getId()) {
                renderer.onEnemyHit(hit.roomInstanceId(), hit.targetId(), hit.timestamp());
            }
        });
        overlays = new GameplayOverlays(game, hud.stage(), session, flow, this::clearInput,
                () -> showOverlay(GameplayFlow.Overlay.NONE), this::retry, this::nextRoom, this::openShop);
        stories = new BossStoryController(game, hud.stage(), session, () -> {
            clearInput();
            showOverlay(session.room().getState() == RoomState.VICTORY ? GameplayFlow.Overlay.VICTORY : GameplayFlow.Overlay.NONE);
            session.tick(0, Vector2.Zero);
        });
        inputGate = new ViewportInputGate(camera.viewport(), flow::blocksGameplay, () -> Gdx.graphics.getHeight(), hud::blocksPointer);
        processor = new InputMultiplexer(hud.stage(), inputGate, input);
    }
    @Override public void show() { game.audio().setCombatBlocked(false); Gdx.input.setInputProcessor(processor); }
    @Override public void render(float delta) {
        syncState();
        var frame = input.captureFrame();
        if (!flow.blocksGameplay()) {
            movement = frame.movementDirection();
            if (frame.actions().contains(GameAction.TOGGLE_SKILL_AIM)) toggleAim();
            if (frame.actions().contains(GameAction.DASH)) {
                var result = session.combat().requestDash(movement); hud.reportAction(result);
                if (result == io.github.pyralis.combat.ActionResult.SUCCESS) { aiming = false; preview = null; }
            }
            if (!frame.secondaryPresses().isEmpty()) { aiming = false; preview = null; }
            if (frame.actions().contains(GameAction.USE_HEALTH_POTION)) usePotion(true);
            if (frame.actions().contains(GameAction.USE_MANA_POTION)) usePotion(false);
            clock.advance(delta, false, () -> { session.tick(FixedStepClock.STEP, movement); syncState(); });
            follow();
            for (PointerPress click : frame.primaryPresses()) {
                if (!inputGate.contains(click.screenX(), click.screenY()) || flow.blocksGameplay()) continue;
                WorldPoint point = camera.screenToWorld(click);
                if (session.room().getState() != RoomState.ACTIVE) continue;
                if (aiming) {
                    var result = session.combat().requestSkill(point);
                    hud.reportAction(result);
                    if (result == io.github.pyralis.combat.ActionResult.SUCCESS) { aiming = false; preview = null; }
                } else {
                    List<CombatEntity> enemies = session.enemies().stream().filter(entity -> entity.isAlive()).map(entity -> (CombatEntity) entity).toList();
                    var selected = Targeting.getTargetAtPosition(new Position(point.x(), point.y()), enemies);
                    target = selected == null ? null : selected.getId();
                    if (target != null) hud.reportAction(session.combat().requestBasicAttack(target));
                }
            }
            if (frame.actions().contains(GameAction.INTERACT) && session.portals().canInteract(
                    session.player().getPosition().getX(), session.player().getPosition().getY())) showOverlay(GameplayFlow.Overlay.PORTAL);
        } else { clock.advance(delta, true, () -> {}); movement.setZero(); }
        if (aiming && !flow.blocksGameplay() && inputGate.contains(Gdx.input.getX(), Gdx.input.getY())) {
            preview = session.combat().preview(camera.screenToWorld(new PointerPress(Gdx.input.getX(), Gdx.input.getY())));
        } else preview = null;
        if (target != null && session.enemies().stream().noneMatch(e -> e.getId() == target && e.isAlive())) target = null;
        sound.update();
        for (var reward : session.room().drainRewardEvents()) {
            sound.reward(reward);
            var origin = session.enemies().stream().filter(enemy -> enemy.getId() == reward.entityId())
                    .findFirst().map(enemy -> new WorldPoint(enemy.getPosition().getX(), enemy.getPosition().getY()))
                    .orElse(session.geometry().portalSpawn());
            if (reward.gold() > 0) acceptRewardVisual(new RewardVisualEvent(reward.id() + ":gold", RewardVisualEvent.Currency.GOLD, reward.gold(), origin));
            if (reward.souls() > 0) acceptRewardVisual(new RewardVisualEvent(reward.id() + ":soul", RewardVisualEvent.Currency.SOUL, reward.souls(), origin));
        }
        flow.advancePresentation(delta);
        if (!flow.blocksGameplay() && session.room().getState() != RoomState.LOADING) animationTime += Math.max(0, delta);
        // Cleared-room walking bypasses combat, whose facing and timers stay frozen.
        float facingX = session.room().getState() == RoomState.PORTAL_READY
                ? movement.x : session.combat().facing().x;
        renderer.render(map, camera, session, flow.grayscale(), !movement.isZero()
                && !flow.blocksGameplay() && session.room().getState() != RoomState.LOADING, facingX, target, preview, animationTime);
        if (flow.blocksGameplay()) hud.renderDamageNumbers(camera, session, delta, true);
        hud.update(session, target, aiming); overlays.sync(); hud.render(delta);
        if (!flow.blocksGameplay()) hud.renderDamageNumbers(camera, session, delta, false);
    }
    private void syncState() {
        if (session.player().getVitals().isDead()) {
            session.tick(0, Vector2.Zero); showOverlay(GameplayFlow.Overlay.FAILURE); return;
        }
        switch (session.room().getState()) {
            case STORY -> { showOverlay(GameplayFlow.Overlay.STORY); overlays.sync(); stories.sync(); }
            case VICTORY -> showOverlay(GameplayFlow.Overlay.VICTORY);
            default -> { }
        }
    }
    private void follow() { camera.follow(new WorldPoint(session.player().getPosition().getX(), session.player().getPosition().getY())); }
    private void onEscape() {
        if (overlays.settingsOpen()) return;
        if (flow.overlay() == GameplayFlow.Overlay.SHOP && shopView != null) { shopView.escape(); return; }
        if (aiming) { aiming = false; preview = null; return; }
        if (flow.overlay() == GameplayFlow.Overlay.NONE) showOverlay(GameplayFlow.Overlay.PAUSE);
        else if (flow.overlay() == GameplayFlow.Overlay.PAUSE || flow.overlay() == GameplayFlow.Overlay.PORTAL) showOverlay(GameplayFlow.Overlay.NONE);
    }
    private void toggleAim() { if (!flow.blocksGameplay() && session.combat().canAct()) aiming = !aiming; }
    private void showOverlay(GameplayFlow.Overlay next) {
        if (flow.overlay() == next) return;
        flow.show(next); session.setGameplayBlocked(flow.blocksGameplay()); clearInput(); game.audio().setCombatBlocked(flow.blocksGameplay());
        if (next == GameplayFlow.Overlay.FAILURE || next == GameplayFlow.Overlay.VICTORY) sound.outcome(next == GameplayFlow.Overlay.VICTORY);
    }
    private void clearInput() { input.clear(); clock.clear(); aiming = false; preview = null; target = null; movement.setZero(); }
    private void usePotion(boolean hp) {
        if (io.github.pyralis.economy.PotionService.use(session, hp)) game.audio().ui(hp ? "potion-hp" : "potion-mp");
        else game.audio().ui("ui-denied");
    }
    public boolean acceptCombatAudio(io.github.pyralis.audio.CombatAudioEvent event) { return sound.accept(event, flow.blocksGameplay()); }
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
        if (!result.success()) { game.audio().ui("ui-denied"); errorDialog(result.messageVi()); return; }
        if (shopView != null) shopView.hide();
        session.portals().releaseActivePortal();
        var carryover = context.isCrossChapter() ? null : session.combat().snapshot();
        clearInput(); game.openRoom(session.campaign(), context.isCrossChapter() ? null : session.currentVitals(), carryover);
    }
    private void errorDialog(String message) {
        overlays.refresh(); overlays.sync();
        var dialog = new com.badlogic.gdx.scenes.scene2d.ui.Dialog("Chưa thể hoàn tất", game.skin()) {
            @Override public void hide() { super.hide(null); }
        };
        dialog.padTop(38); dialog.text(message); dialog.getContentTable().pad(24); dialog.button("Đóng"); dialog.show(hud.stage(), null);
    }
    public StoryReader storyReader() { return stories.reader(); }
    public RoomPlaySession session() { return session; }
    public GameplayFlow flow() { return flow; }
    public CameraRig camera() { return camera; }
    public boolean acceptRewardVisual(RewardVisualEvent event) { return hud.showReward(event, camera); }
    public int activeRewardVisuals() { return hud.activeRewards(); }
    public SkillPreviewSnapshot skillPreview() { return preview; }
    public Long selectedTargetId() { return target; }
    @Override public void resize(int width, int height) { camera.resize(width, height); hud.stage().getViewport().update(width, height, true); }
    @Override public void pause() { stories.pause(); if (!flow.blocksGameplay()) showOverlay(GameplayFlow.Overlay.PAUSE); clearInput(); }
    @Override public void resume() { clearInput(); }
    @Override public void hide() { game.audio().setCombatBlocked(true); clearInput(); if (Gdx.input.getInputProcessor() == processor) Gdx.input.setInputProcessor(null); }
    @Override public void dispose() { if (shopView != null) shopView.hide(); stories.close(); hud.close(); renderer.close(); session.close(); map.close(); }
}