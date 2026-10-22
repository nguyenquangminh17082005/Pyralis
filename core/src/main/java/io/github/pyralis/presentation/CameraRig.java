package io.github.pyralis.presentation;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.pyralis.input.PointerPress;
import io.github.pyralis.world.WorldPoint;
import java.util.Objects;

/** World camera using the shared 16:9 design viewport and map-bound clamping. */
public final class CameraRig {
    public static final float WORLD_VIEW_WIDTH = 20f;
    public static final float WORLD_VIEW_HEIGHT = 11.25f;

    private final OrthographicCamera camera;
    private final FitViewport viewport;
    private float mapWidth = WORLD_VIEW_WIDTH;
    private float mapHeight = WORLD_VIEW_HEIGHT;
    private WorldPoint target = new WorldPoint(WORLD_VIEW_WIDTH / 2f, WORLD_VIEW_HEIGHT / 2f);

    public CameraRig() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(WORLD_VIEW_WIDTH, WORLD_VIEW_HEIGHT, camera);
        camera.position.set(target.x(), target.y(), 0f);
        camera.update();
    }

    public void setMapBounds(float mapWidth, float mapHeight) {
        if (mapWidth <= 0f || mapHeight <= 0f) {
            throw new IllegalArgumentException("Map bounds must be positive.");
        }
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
        follow(target);
    }

    public void follow(WorldPoint target) {
        this.target = Objects.requireNonNull(target, "target");
        float halfWidth = viewport.getWorldWidth() / 2f;
        float halfHeight = viewport.getWorldHeight() / 2f;
        float x = mapWidth <= viewport.getWorldWidth()
                ? mapWidth / 2f
                : MathUtils.clamp(target.x(), halfWidth, mapWidth - halfWidth);
        float y = mapHeight <= viewport.getWorldHeight()
                ? mapHeight / 2f
                : MathUtils.clamp(target.y(), halfHeight, mapHeight - halfHeight);
        camera.position.set(x, y, 0f);
        camera.update();
    }

    public void resize(int screenWidth, int screenHeight) {
        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }
        viewport.update(screenWidth, screenHeight, true);
        follow(target);
    }

    public void apply() {
        viewport.apply();
    }

    public WorldPoint screenToWorld(PointerPress press) {
        var point = press.toWorld(viewport);
        return new WorldPoint(point.x, point.y);
    }

    public OrthographicCamera camera() {
        return camera;
    }

    public FitViewport viewport() {
        return viewport;
    }
}
