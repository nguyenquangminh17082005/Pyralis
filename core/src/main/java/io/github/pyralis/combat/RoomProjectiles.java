package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import io.github.pyralis.model.Team;
import io.github.pyralis.world.CollisionWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Continuous sweeps choose the first target or wall; pool ownership stays in the room. */
public final class RoomProjectiles implements AutoCloseable {
    public record View(long attackId, float x, float y, float radius, Team team, boolean skill, DamageType type, float directionDegrees, float bornAt) {}
    public record PoolStats(int created, int active, int obtained, int returned) {}
    private int created, obtained, returned;
    private final Pool<Projectile> pool = new Pool<>(16, 128) {
        @Override protected Projectile newObject() { created++; return new Projectile(); }
    };
    private final ArrayList<Projectile> active = new ArrayList<>();
    private final CollisionWorld collision;
    private final Map<Long, CombatEntity> entities;
    private final CombatSystem damage;
    public RoomProjectiles(CollisionWorld collision, Map<Long, CombatEntity> entities, CombatSystem damage) {
        this.collision = collision; this.entities = entities; this.damage = damage;
    }
    public boolean canSpawn() { return active.size() < 128; }
    public boolean launch(CombatEntity owner, long attackId, Vector2 direction, float speed, float radius,
                          float range, float coefficient, DamageType type, float time, boolean skill) {
        var stats = owner.getEffectiveStats();
        return launchConfigured(owner,attackId,CombatGeometry.point(owner),direction,speed,radius,range,coefficient,
                stats.getTotalAttackPower()*coefficient,stats.getTotalCritRate(),stats.getTotalCritMultiplier(),type,time,skill);
    }
    public boolean launchRaw(CombatEntity owner, long attackId, Vector2 origin, Vector2 direction, float speed,
                             float radius, float range, int rawDamage, DamageType type, float time) {
        return launchConfigured(owner,attackId,origin,direction,speed,radius,range,0,rawDamage,0,1,type,time,false);
    }
    private boolean launchConfigured(CombatEntity owner, long attackId, Vector2 origin, Vector2 direction,
                                      float speed, float radius, float range, float coefficient, float raw,
                                      float critRate, float critMultiplier, DamageType type, float time, boolean skill) {
        if (!canSpawn() || direction.isZero(.00001f)) return false;
        Projectile projectile = pool.obtain(); obtained++;
        var velocity = new Vector2(direction).nor().scl(speed);
        projectile.init(owner.getId(),owner.getTeam(),coefficient,type,new Position(origin.x,origin.y),new Position(velocity.x,velocity.y),range);
        projectile.configure(attackId,radius,raw,critRate,critMultiplier,time,skill);active.add(projectile);return true;
    }
    public void update(float startTime, float endTime) {
        for (int index = active.size() - 1; index >= 0; index--) {
            Projectile projectile = active.get(index);
            float startAt = Math.max(startTime, projectile.bornAt());
            if (endTime <= startAt) continue;
            Vector2 start = new Vector2(projectile.getPosition().getX(), projectile.getPosition().getY());
            float traveledTime = projectile.advance(endTime - startAt);
            Vector2 end = new Vector2(projectile.getPosition().getX(), projectile.getPosition().getY());
            float wall = collision.castSegment(start, end, projectile.getRadius())
                    .map(hit -> hit.fraction()).orElse(Float.POSITIVE_INFINITY);
            float first = Float.POSITIVE_INFINITY; CombatEntity target = null;
            for (CombatEntity candidate : entities.values()) {
                if (candidate.getVitals().isDead() || candidate.getTeam() == projectile.getTeam()) continue;
                float fraction = CombatGeometry.segmentFraction(start, end, candidate, projectile.getRadius());
                if (fraction < first || (Float.isFinite(fraction) && fraction == first && target != null && candidate.getId() < target.getId())) {
                    first = fraction; target = candidate;
                }
            }
            // Wall wins ties, preventing hits leaking through the front face of a wall.
            if (target != null && first < wall) {
                damage.queueDamage(projectile.hit(target.getId(), startAt + traveledTime * first));
                release(index);
            } else if (wall <= 1f || projectile.expired()) release(index);
        }
    }
    private void release(int index) { pool.free(active.remove(index)); returned++; }
    public List<View> views() {
        return active.stream().map(p -> new View(p.getAttackId(), p.getPosition().getX(), p.getPosition().getY(),
                p.getRadius(), p.getTeam(), p.skill(), p.getDamageType(), p.directionDegrees(), p.bornAt())).toList();
    }
    public PoolStats stats() { return new PoolStats(created, active.size(), obtained, returned); }
    public void clear() { for (int i = active.size() - 1; i >= 0; i--) release(i); }
    @Override public void close() { clear(); pool.clear(); }
}
