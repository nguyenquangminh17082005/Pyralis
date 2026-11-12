package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.input.GameAction;
import io.github.pyralis.input.InputFrame;
import io.github.pyralis.input.LibGdxInputAdapter;
import io.github.pyralis.input.PointerPress;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.movement.PlayerMovement;
import io.github.pyralis.world.TiledRoom;
import io.github.pyralis.world.TiledRoomLoader;
import io.github.pyralis.world.WorldPoint;
import java.util.ArrayDeque;
import java.util.Deque;

/** Small integration screen proving input, map loading, camera and collision work together. */
public final class GameScreen implements Screen {
    private static final float PROTOTYPE_MOVE_SPEED = 3.5f;
    private static final float PLAYER_HITBOX_SIZE = PlayableCharacterFactory.PLAYER_HITBOX_SIZE;
    private static final float FIXED_STEP = 1f / 60f;
    private static final float MAX_FRAME_DELTA = 0.25f;
    private static final int MAX_CATCH_UP_STEPS = 8;

    private final LibGdxInputAdapter inputAdapter = new LibGdxInputAdapter();
    private final CameraRig cameraRig = new CameraRig();
    private final ShapeRenderer shapeRenderer = new ShapeRenderer();
    private final Deque<PointerPress> pendingClicks = new ArrayDeque<>();
    private final TiledRoom room;
    private final PlayerMovement playerMovement;
    private final CombatEntity playerEntity;
    private final CampaignNavigationBar navigation;
    private final InputMultiplexer inputProcessor;

    private Rectangle playerHitbox;
    private WorldPoint lastAimPoint;
    private float accumulatedTime;

    public GameScreen() {
        this(null, null);
    }

    public GameScreen(CampaignSession campaign) {
        this(null, campaign);
    }

    public GameScreen(PyralisGame game, CampaignSession campaign) {
        room = new TiledRoomLoader(GameAssetDirectory.locate()).load("maps/test-room.tmx");
        playerMovement = new PlayerMovement(room.collisionWorld());
        WorldPoint spawn = room.playerSpawn();
        playerEntity = campaign != null ? PlayableCharacterFactory.create(campaign, spawn) : null;
        playerHitbox = new Rectangle(spawn.x() - PLAYER_HITBOX_SIZE / 2f,
                spawn.y() - PLAYER_HITBOX_SIZE / 2f,
                PLAYER_HITBOX_SIZE, PLAYER_HITBOX_SIZE);
        if (room.collisionWorld().isBlocked(playerHitbox)) {
            room.close();
            throw new IllegalStateException("The authored player spawn is blocked by the walls layer.");
        }
        cameraRig.setMapBounds(room.widthTiles(), room.heightTiles());
        followPlayer();
        navigation = game == null ? null : new CampaignNavigationBar(game, campaign, this::clearInput);
        inputProcessor = navigation == null ? new InputMultiplexer(inputAdapter)
                : new InputMultiplexer(navigation.stage(), inputAdapter);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(inputProcessor);
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.055f, 0.045f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        InputFrame frame = inputAdapter.captureFrame();
        if (navigation != null && frame.actions().contains(GameAction.BACK)) navigation.requestMenu();
        if (navigation == null || !navigation.blocksGameplay()) {
            pendingClicks.addAll(frame.primaryPresses());
            updatePlayer(frame.movementDirection(), delta);
            updateAimPoint();
        }
        drawWorld();
        if (navigation != null) navigation.render(delta);
    }

    private void updatePlayer(Vector2 direction, float delta) {
        accumulatedTime += Math.min(delta, MAX_FRAME_DELTA);
        int steps = 0;
        while (accumulatedTime >= FIXED_STEP && steps < MAX_CATCH_UP_STEPS) {
            playerHitbox = playerMovement.move(playerHitbox, direction,
                    playerEntity == null ? PROTOTYPE_MOVE_SPEED
                            : playerEntity.getEffectiveStats().getTotalRunSpeed(), FIXED_STEP);
            if (playerEntity != null) {
                playerEntity.getPosition().setX(playerHitbox.x + playerHitbox.width / 2f);
                playerEntity.getPosition().setY(playerHitbox.y + playerHitbox.height / 2f);
            }
            followPlayer();
            accumulatedTime -= FIXED_STEP;
            steps++;
        }
        if (steps == MAX_CATCH_UP_STEPS && accumulatedTime >= FIXED_STEP) {
            accumulatedTime = 0f;
        }
        if (steps == 0) {
            followPlayer();
        }
    }

    private void followPlayer() {
        cameraRig.follow(new WorldPoint(
                playerHitbox.x + playerHitbox.width / 2f,
                playerHitbox.y + playerHitbox.height / 2f));
    }

    private void updateAimPoint() {
        while (!pendingClicks.isEmpty()) {
            lastAimPoint = cameraRig.screenToWorld(pendingClicks.removeFirst());
        }
    }

    private void drawWorld() {
        cameraRig.apply();
        room.render(cameraRig.camera());
        shapeRenderer.setProjectionMatrix(cameraRig.camera().combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.31f, 0.86f, 0.76f, 1f);
        shapeRenderer.rect(playerHitbox.x, playerHitbox.y,
                playerHitbox.width, playerHitbox.height);
        if (lastAimPoint != null) {
            shapeRenderer.setColor(1f, 0.86f, 0.28f, 1f);
            shapeRenderer.circle(lastAimPoint.x(), lastAimPoint.y(), 0.12f, 12);
        }
        shapeRenderer.end();
    }

    @Override
    public void resize(int width, int height) {
        cameraRig.resize(width, height);
        if (navigation != null) navigation.stage().getViewport().update(width, height, true);
    }

    private void clearInput() {
        inputAdapter.clear();
        pendingClicks.clear();
        lastAimPoint = null;
        accumulatedTime = 0f;
    }

    @Override
    public void pause() {
        clearInput();
    }

    @Override
    public void resume() {
        clearInput();
    }

    @Override
    public void hide() {
        clearInput();
        if (Gdx.input.getInputProcessor() == inputProcessor) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        if (navigation != null) navigation.dispose();
        shapeRenderer.dispose();
        room.close();
    }
}
