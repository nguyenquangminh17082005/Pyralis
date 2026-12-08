package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.MeleeEntity;
import io.github.pyralis.movement.PlayerMovement;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.world.CollisionWorld;

/** Dash direction is locked at acceptance; a swept body stops at the first wall. */
final class PlayerDash {
    private static final int MELEE_STAMINA_COST = 18;
    private static final int DEFAULT_STAMINA_COST = 25;
    private static final float DASH_DURATION = .18f;
    private static final float MELEE_PROTECTED_DURATION = .18f;
    private static final float DEFAULT_PROTECTED_DURATION = .12f;
    private static final float MELEE_COOLDOWN = .6f;
    private static final float DEFAULT_COOLDOWN = .8f;

    private final CombatEntity player;
    private final CollisionWorld collision;
    private final PlayerMovement walking;
    private final Vector2 facing = new Vector2(1, 0), direction = new Vector2(1, 0);
    private float startedAt = -1, until = -1, protectedUntil = -1, nextAt;

    PlayerDash(CombatEntity player, CollisionWorld collision) {
        this.player = player; this.collision = collision; walking = new PlayerMovement(collision);
    }

    int staminaCost() {
        return player instanceof MeleeEntity ? MELEE_STAMINA_COST : DEFAULT_STAMINA_COST;
    }

    private float protectedDuration() {
        return player instanceof MeleeEntity ? MELEE_PROTECTED_DURATION : DEFAULT_PROTECTED_DURATION;
    }

    private float cooldownDuration() {
        return player instanceof MeleeEntity ? MELEE_COOLDOWN : DEFAULT_COOLDOWN;
    }

    ActionResult start(Vector2 movement, float time) {
        if (time + .000001f < nextAt || active(time)) return ActionResult.ON_COOLDOWN;
        if (player.getVitals().getStamina() < staminaCost()) return ActionResult.NOT_ENOUGH_STAMINA;
        if (movement == null || !Float.isFinite(movement.x) || !Float.isFinite(movement.y)) return ActionResult.BLOCKED;
        direction.set(movement.isZero(.00001f) ? facing : new Vector2(movement).nor()); facing.set(direction);
        startedAt = time;
        until = time + DASH_DURATION;
        protectedUntil = time + protectedDuration();
        nextAt = time + cooldownDuration();
        return ActionResult.SUCCESS;
    }

    void move(Vector2 movement, float speed, float start, float delta) {
        if (delta <= 0) return;
        float end = start + delta;
        float dashSeconds = Math.max(0, Math.min(end, until) - Math.max(start, startedAt));
        if (dashSeconds > 0) {
            var origin = CombatGeometry.point(player);
            var destination = new Vector2(direction).scl(9f * dashSeconds).add(origin);
            float radius = Math.max(player.getHitbox().getWidth(), player.getHitbox().getHeight()) * .5f;
            var hit = collision.castSegment(origin, destination, radius);
            if (hit.isPresent()) {
                float fraction = Math.max(0, hit.get().fraction());
                float travel = Math.max(0, 9f * dashSeconds * fraction - .00001f);
                setPosition(new Vector2(direction).scl(travel).add(origin));
                until = start + dashSeconds * fraction; protectedUntil = Math.min(protectedUntil, until);
                return;
            }
            setPosition(destination);
        }
        float walkingSeconds = Math.max(0, delta - dashSeconds);
        if (walkingSeconds > 0) {
            if (!movement.isZero(.00001f)) face(movement);
            var moved = walking.move(RoomPlaySession.hitbox(player), movement, speed, walkingSeconds);
            setPosition(new Vector2(moved.x + moved.width / 2f, moved.y + moved.height / 2f));
        }
    }

    private void setPosition(Vector2 position) { player.getPosition().setX(position.x); player.getPosition().setY(position.y); }
    void face(Vector2 direction) { if (direction != null && !direction.isZero(.00001f)) facing.set(direction).nor(); }
    Vector2 facing() { return new Vector2(facing); }
    boolean active(float time) { return startedAt <= time && time + .000001f < until; }
    boolean protects(float timestamp) { return timestamp >= startedAt && timestamp + .000001f < protectedUntil; }
    float remaining(float time) { return Math.max(0, nextAt - time); }
    void stop(float time) { until = Math.min(until, time); protectedUntil = Math.min(protectedUntil, time); }
    void restore(CombatCarryover state) { nextAt = state.dash(); face(new Vector2(state.facingX(), state.facingY())); }
}