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
                () -> showOverlay(GameplayFlow.Overlay.NONE), this::retry, this::nextRoom);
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
            case STORY -> showOverlay(GameplayFlow.Overlay.STORY);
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
    private void nextRoom() {
        var handle = session.portals().getActivePortalHandle();
        if (handle == null || !handle.sourceChapterId().equals(handle.destinationChapterId())) return;
        var context = session.portals().confirmTransition(session.campaign().getCampaignId(), false, session.campaign().isShopUnlocked());
        if (!session.room().beginTransition()) return;
        session.campaign().advanceToDestination(context, null);
        clearInput(); game.openRoom(session.campaign(), session.currentVitals());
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
