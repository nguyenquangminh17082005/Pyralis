package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.MathUtils;
import io.github.pyralis.combat.SkillPreviewSnapshot;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.world.TiledRoom;
import java.util.ArrayList;

/** Renders the entire world to a buffer; grayscale never touches the UI Stage. */
final class RoomWorldRenderer implements AutoCloseable {
    private static final String VERTEX = """
        attribute vec4 a_position; attribute vec4 a_color; attribute vec2 a_texCoord0;
        uniform mat4 u_projTrans; varying vec4 v_color; varying vec2 v_texCoords;
        void main(){v_color=a_color;v_color.a*=255.0/254.0;v_texCoords=a_texCoord0;gl_Position=u_projTrans*a_position;}
        """;
    private static final String FRAGMENT = """
        #ifdef GL_ES
        precision mediump float;
        #endif
        varying vec4 v_color; varying vec2 v_texCoords; uniform sampler2D u_texture; uniform float u_gray;
        void main(){vec4 c=v_color*texture2D(u_texture,v_texCoords);float l=dot(c.rgb,vec3(0.299,0.587,0.114));gl_FragColor=vec4(mix(c.rgb,vec3(l),u_gray),c.a);}
        """;
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final WorldSpriteBank sprites = new WorldSpriteBank();
    private final CombatEffectBank effects = new CombatEffectBank();
    private final HazardRenderer hazards = new HazardRenderer();
    private final Matrix4 screenProjection = new Matrix4();
    private final EnemyHpBarRenderer enemyHpBars = new EnemyHpBarRenderer();
    private final ShaderProgram grayscale = new ShaderProgram(VERTEX, FRAGMENT);
    private FrameBuffer buffer;
    private TextureRegion bufferedRegion;
    private boolean facingLeft;

    RoomWorldRenderer() {
        if (!grayscale.isCompiled()) throw new IllegalStateException(grayscale.getLog());
    }

    void render(TiledRoom map, CameraRig camera, RoomPlaySession session, float gray,
                boolean walking, float facingX, Long targetId, SkillPreviewSnapshot preview, float animationTime) {
        int width = Gdx.graphics.getBackBufferWidth(), height = Gdx.graphics.getBackBufferHeight();
        if (width <= 0 || height <= 0) return;
        ensureBuffer(width, height);
        if (facingX != 0) facingLeft = facingX < 0;
        buffer.begin();
        Gdx.gl.glClearColor(0.035f, 0.035f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.apply(); map.render(camera.camera());
        shapes.setProjectionMatrix(camera.camera().combined);
        batch.setProjectionMatrix(camera.camera().combined);
        hazards.draw(batch, shapes, session.hazardStates());
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        var portal = session.portals().getActivePortalHandle();
        if (portal != null) {
            shapes.setColor(0.43f, 0.23f, 0.75f, 0.65f);
            shapes.ellipse(portal.x() - 0.6f, portal.y() - 0.25f, 1.2f, 0.6f, 32);
            shapes.setColor(0.75f, 0.55f, 1f, 0.7f);
            shapes.ellipse(portal.x() - 0.4f, portal.y() - 0.12f, 0.8f, 0.33f, 32);
        }
        for (var projectile : session.combat().projectiles()) {
            if (projectile.team() == io.github.pyralis.model.Team.PLAYER) continue;
            shapes.setColor(projectile.team() == io.github.pyralis.model.Team.ENEMY
                    ? projectile.type() == io.github.pyralis.combat.DamageType.MAGICAL ? Color.VIOLET : Color.SALMON
                    : projectile.skill() ? Color.ORANGE : Color.CYAN);
            shapes.circle(projectile.x(), projectile.y(), projectile.radius(), 10);
        }
        shapes.end();

        var enemyStates = session.combat().enemyStates().stream().collect(java.util.stream.Collectors.toMap(
                io.github.pyralis.combat.EnemyStateView::entityId, view -> view));

        // E4.2: Vẽ cảnh báo báo đòn ở lớp sàn (dưới sprite) để không che nhân vật khi đông quái
        if (session.room().getState() == io.github.pyralis.progression.RoomState.ACTIVE) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapes.begin(ShapeRenderer.ShapeType.Line);
            for (var state : enemyStates.values()) {
                EnemyTelegraphRenderer.draw(shapes, state, map.collisionWorld());
            }
            shapes.end();
        }

        batch.setProjectionMatrix(camera.camera().combined); batch.begin();
        ArrayList<CombatEntity> actors = new ArrayList<>();
        actors.add(session.player());
        session.enemies().stream().filter(entity -> entity.isAlive()).forEach(actors::add);
        actors.sort(io.github.pyralis.combat.Targeting.DRAW_ORDER);
        for (CombatEntity actor : actors) {
            boolean blinking = actor == session.player() && session.combat().isInvulnerable()
                    && ((int)(session.simulationTime() * 16f) % 2 == 0);
            batch.setColor(1, 1, 1, blinking ? .4f : 1f);
            var state = enemyStates.get(actor.getId());
            if (state != null && session.room().getState() != io.github.pyralis.progression.RoomState.LOADING)
                sprites.draw(batch, session.campaign().getCharacterId(), actor, state.animation(),
                        MathUtils.cosDeg(state.facingDegrees()) < 0, state.animationTime(), state.progress());
            else if (actor == session.player() && session.combat().visuals().pose() != null) {
                var pose = session.combat().visuals().pose();
                sprites.draw(batch, session.campaign().getCharacterId(), actor, pose.animation(), facingLeft,
                        pose.age(session.simulationTime()), -1);
            } else sprites.draw(batch, session.campaign().getCharacterId(), actor,
                    actor == session.player() && walking, actor == session.player() && facingLeft, animationTime);
        }
        batch.setColor(Color.WHITE);
        float now = session.simulationTime();
        for (var projectile : session.combat().projectiles()) {
            if (projectile.team() != io.github.pyralis.model.Team.PLAYER) continue;
            effects.draw(batch, projectile.skill() ? "primordial-flame" : "mage-bolt", projectile.x(), projectile.y(),
                    projectile.directionDegrees(), now - projectile.bornAt(), projectile.radius() / (projectile.skill() ? 6f / 32f : 3f / 32f));
        }
        for (var trace : session.combat().traces()) {
            float duration = trace.skill() ? .20f : .12f;
            effects.draw(batch, trace.skill() ? "ash-cleave" : "slash-basic", trace.x(), trace.y(), trace.angle(),
                    duration - (trace.expiresAt() - now), trace.skill() ? trace.range() / (36f / 32f) : 1f);
        }
        for (var hit : session.combat().visuals().impacts())
            effects.draw(batch, "hit-flash", hit.x(), hit.y(), 0, now - hit.startedAt(), 1);
        batch.end();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        if (session.combat().isDashing()) {
            shapes.setColor(Color.CYAN); var box = RoomPlaySession.hitbox(session.player());
            shapes.rect(box.x, box.y, box.width, box.height);
        }
        if (targetId != null) session.enemies().stream().filter(entity -> entity.getId() == targetId && entity.isAlive()).findFirst().ifPresent(entity -> {
            shapes.setColor(Color.GOLD);
            float centerY = entity.getPosition().getY() + entity.getHitboxSize() * 0.35f;
            shapes.circle(entity.getPosition().getX(), centerY, entity.getHitboxSize() * 0.95f, 24);
        });
        if (Boolean.getBoolean("pyralis.debugHitboxes")) for (CombatEntity actor : actors) {
            var box = RoomPlaySession.hitbox(actor); shapes.setColor(actor == session.player() ? Color.GREEN : Color.CORAL);
            shapes.rect(box.x, box.y, box.width, box.height);
        }
        if (preview != null) drawPreview(preview, session.combat().skillReady());
        shapes.end();
        enemyHpBars.render(shapes, session);
        buffer.end();
        Gdx.gl.glViewport(0, 0, width, height);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(screenProjection.setToOrtho2D(0, 0, width, height));
        batch.setShader(grayscale); batch.setColor(Color.WHITE); batch.begin();
        grayscale.setUniformf("u_gray", gray);
        batch.draw(bufferedRegion, 0, 0, width, height);
        batch.end(); batch.setShader(null);
    }

    private void drawPreview(SkillPreviewSnapshot preview, boolean ready) {
        shapes.setColor(!ready ? Color.GRAY : preview.blocked() ? Color.SALMON : Color.CYAN);
        var origin = preview.origin();
        if (preview.shape() == SkillPreviewSnapshot.Shape.LINE) {
            shapes.line(origin.x(), origin.y(), preview.end().x(), preview.end().y());
            float dx = preview.end().x() - origin.x(), dy = preview.end().y() - origin.y();
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length > 0.0001f) {
                float nx = -dy / length * preview.radius(), ny = dx / length * preview.radius();
                shapes.line(origin.x() + nx, origin.y() + ny, preview.end().x() + nx, preview.end().y() + ny);
                shapes.line(origin.x() - nx, origin.y() - ny, preview.end().x() - nx, preview.end().y() - ny);
            }
            shapes.circle(preview.end().x(), preview.end().y(), preview.radius(), 20);
        } else {
            float start = preview.directionDegrees() - preview.coneDegrees() / 2f;
            shapes.arc(origin.x(), origin.y(), preview.range(), start, preview.coneDegrees(), 32);
            for (float angle : new float[]{start, start + preview.coneDegrees()}) {
                shapes.line(origin.x(), origin.y(), origin.x() + MathUtils.cosDeg(angle) * preview.range(),
                        origin.y() + MathUtils.sinDeg(angle) * preview.range());
            }
        }
    }

    private void ensureBuffer(int width, int height) {
        if (buffer != null && buffer.getWidth() == width && buffer.getHeight() == height) return;
        if (buffer != null) buffer.dispose();
        buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        bufferedRegion = new TextureRegion(buffer.getColorBufferTexture()); bufferedRegion.flip(false, true);
    }

    @Override
    public void close() {
        enemyHpBars.clear();
        hazards.close(); effects.close(); sprites.close(); shapes.dispose(); batch.dispose(); grayscale.dispose();
        if (buffer != null) buffer.dispose();
    }

    void onEnemyHit(String roomInstanceId, long enemyId, float simulationTime) {
        enemyHpBars.onEnemyHit(roomInstanceId, enemyId, simulationTime);
    }
}
