package io.github.pyralis.combat;

import com.badlogic.gdx.utils.Pool.Poolable;
import io.github.pyralis.model.Bounds;
import io.github.pyralis.model.Entity;
import io.github.pyralis.model.Position;
import io.github.pyralis.model.Team;

/** Mutable pool member. Views copy its state; no screen retains this object. */
public final class Projectile extends Entity implements Poolable {
    private long ownerId, attackId;
    private Team team;
    private DamageType damageType;
    private float coefficient, rawDamage, critRate, critMultiplier;
    private float velocityX, velocityY, maxRange, distanceTraveled, radius, bornAt;
    private boolean skill;
    public Projectile() { super(0, new Position(0, 0), new Bounds(.2f, .2f)); reset(); }
    public void init(long ownerId, Team team, float coefficient, DamageType type,
                     Position position, Position velocity, float maxRange) {
        reset(); this.ownerId = ownerId; this.team = team; this.coefficient = coefficient; damageType = type;
        getPosition().setX(position.getX()); getPosition().setY(position.getY());
        velocityX = velocity.getX(); velocityY = velocity.getY(); this.maxRange = maxRange;
    }
    public void configure(long attack, float radius, float raw, float critRate, float critMultiplier, float bornAt, boolean skill) {
        attackId = attack; this.radius = radius; getHitbox().resize(radius * 2, radius * 2); rawDamage = raw; this.critRate = critRate;
        this.critMultiplier = critMultiplier; this.bornAt = bornAt; this.skill = skill;
    }
    public float advance(float delta) {
        float speed = (float) Math.hypot(velocityX, velocityY);
        float distance = Math.min(Math.max(0, maxRange - distanceTraveled), speed * Math.max(0, delta));
        if (speed > 0) {
            getPosition().setX(getPosition().getX() + velocityX / speed * distance);
            getPosition().setY(getPosition().getY() + velocityY / speed * distance);
        }
        distanceTraveled += distance; return speed == 0 ? 0 : distance / speed;
    }
    public DamageEvent hit(long target, float time) {
        return DamageEvent.fixed(ownerId, target, attackId, rawDamage, critRate, critMultiplier, damageType, time);
    }
    @Override public void reset() {
        ownerId = 0; attackId = 0; team = null; damageType = null; coefficient = 0; rawDamage = 0;
        velocityX = 0; velocityY = 0; maxRange = 0; distanceTraveled = 0; radius = .1f;
        critRate = 0; critMultiplier = 1; bornAt = 0; skill = false; getHitbox().resize(.2f, .2f);
        getPosition().setX(0); getPosition().setY(0);
    }
    public long getOwnerId() { return ownerId; }
    public long getAttackId() { return attackId; }
    public Team getTeam() { return team; }
    public float getDamageCoefficient() { return coefficient; }
    public DamageType getDamageType() { return damageType; }
    public float getRadius() { return radius; }
    public float getDistanceTraveled() { return distanceTraveled; }
    public float getMaxRange() { return maxRange; }
    public float directionDegrees() { return com.badlogic.gdx.math.MathUtils.atan2(velocityY, velocityX) * com.badlogic.gdx.math.MathUtils.radiansToDegrees; }
    public float bornAt() { return bornAt; }
    public boolean skill() { return skill; }
    public boolean expired() { return distanceTraveled >= maxRange - .00001f; }
}
