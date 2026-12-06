package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.audio.CombatAudioEvent;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Entity;
import io.github.pyralis.model.MeleeEntity;
import io.github.pyralis.model.Position;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.WorldPoint;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/** Player commands, survival timers, room-owned C controllers and one ordered damage pass. */
public final class RoomCombatRuntime implements CombatContext.Actions, AutoCloseable {
    private static final int ASH_CLEAVE_HEAL_PER_HIT = 5;

    public record Trace(float x, float y, float angle, float range, float cone, float expiresAt, boolean skill) {}
    private final CombatEntity player;
    private final Map<Long, CombatEntity> entities = new LinkedHashMap<>();
    private final CollisionWorld collision;
    private final BooleanSupplier enabled;
    private final String roomId;
    private final CombatSystem damage;
    private final RoomProjectiles projectiles;
    private final PlayerBasicAttack basic;
    private final PlayerSurvival survival;
    private final HazardZoneDamage hazardDamage;
    private Supplier<List<HazardStateView>> hazardStates;
    private EnemyCombatRuntime enemiesAI;
    private final Skill skill;
    private final SkillDefinition skillDefinition;
    private final List<Trace> traces = new ArrayList<>();
    private final Set<Long> ashCleaveAttackIds = new HashSet<>();
    private final CombatVisualState visuals = new CombatVisualState();
    private final List<Consumer<CombatHitEvent>> hitListeners = new ArrayList<>();
    private Consumer<CombatAudioEvent> audio = ignored -> {};
    private final Vector2 lastAim = new Vector2(1, 0);
    private long sequence;
    private float time, nextSkillAt;
    private boolean closed;

    public RoomCombatRuntime(CombatEntity player, Collection<? extends CombatEntity> enemies, CollisionWorld collision,
                             String roomId, BooleanSupplier enabled) {
        this(player, enemies, collision, roomId, enabled, Math::random);
    }

    public RoomCombatRuntime(CombatEntity player, Collection<? extends CombatEntity> enemies, CollisionWorld collision,
                             String roomId, BooleanSupplier enabled, DoubleSupplier random) {
        this.player = player; this.collision = collision; this.roomId = roomId; this.enabled = enabled;
        entities.put(player.getId(), player); enemies.forEach(e -> entities.put(e.getId(), e));
        survival = new PlayerSurvival(player, collision);
        damage = new CombatSystem(random); damage.allowHit(survival::allowHit);
        hazardDamage = new HazardZoneDamage(damage);
        damage.onHitResult((event, result) -> {
            survival.onHit(event);
            if (event.getAttackerId() == player.getId()
                    && ashCleaveAttackIds.contains(event.getAttackId())
                    && !player.getVitals().isDead()) {
                player.getVitals().modifyHp(ASH_CLEAVE_HEAL_PER_HIT, player.getBaseStats().getMaxHp());
            }
            emit(CombatAudioEvent.Kind.HIT);
            var target = entities.get(event.getTargetId());
            if (target == null) return;
            float x = target.getPosition().getX();
            float y = target.getPosition().getY();
            visuals.hit(x, y, time);
            var hitEvent = new CombatHitEvent(
                    roomId,
                    roomId + ":hit:" + (++sequence),
                    event.getAttackerId(),
                    target.getId(),
                    result.getFinalDamage(),
                    result.isCrit(),
                    target.getVitals().getHp(),
                    target.getBaseStats().getMaxHp(),
                    x,
                    y,
                    event.getTimestamp()
            );
            for (var listener : List.copyOf(hitListeners)) {
                listener.accept(hitEvent);
            }
        });
        projectiles = new RoomProjectiles(collision, entities, damage);
        basic = new PlayerBasicAttack(player, collision, entities, damage, projectiles);
        boolean melee = player instanceof MeleeEntity;
        skillDefinition = melee ? SkillDefinition.ASH_CLEAVE : SkillDefinition.PRIMORDIAL_FLAME;
        skill = melee ? new ConeSlashSkill(player) : new ProjectileSkill(player);
    }

    public void connectEnemies(List<io.github.pyralis.model.EnemyCombatEntity> enemies, io.github.pyralis.world.NavigationMap navigation) {
        if (enemiesAI != null || closed) throw new IllegalStateException("AI already connected/closed");
        enemiesAI = new EnemyCombatRuntime(player, enemies, navigation, collision, entities, damage, projectiles, () -> ++sequence, this::emit);
    }

    /** B5.1: Gắn nguồn trạng thái bẫy từ C5.1/D5.1 để tự kiểm tra mỗi combat tick. */
    public void connectHazards(Supplier<List<HazardStateView>> hazardStates) {
        if (closed) throw new IllegalStateException("Combat runtime already closed");
        this.hazardStates = hazardStates;
    }

    /** B5.1: Cho phép kiểm tra và áp sát thương bẫy trực tiếp (dùng trong test đơn lẻ hoặc bước ghép). */
    public void applyActiveHazards(Collection<HazardStateView> hazards) {
        if (!available()) return;
        hazardDamage.applyActiveHazards(hazards, time, List.of(player));
    }

    public List<EnemyStateView> enemyStates() { return enemiesAI == null ? List.of() : enemiesAI.views(); }
    public CombatContext context() { return new CombatContext(time, this); }

    public ActionResult requestBasicAttack(Long targetId) {
        CombatEntity target = targetId == null ? null : entities.get(targetId);
        return player.tryBasicAttack(context(), target);
    }

    @Override public ActionResult basic(CombatEntity attacker, Entity target, boolean ranged) {
        if (!canAct() || attacker != player || !(target instanceof CombatEntity victim)
                || entities.get(victim.getId()) != victim || victim.getTeam() == player.getTeam() || victim.getVitals().isDead()
                || ranged == (player instanceof MeleeEntity)) return ActionResult.BLOCKED;
        survival.face(CombatGeometry.point(victim).sub(CombatGeometry.point(player)));
        ActionResult result = basic.begin(victim, ranged, time, ++sequence);
        if (result == ActionResult.SUCCESS) {
            visuals.action("attack", time, ranged ? .24f : .20f);
            if (ranged) survival.applyCastSlow(time);
        }
        if (result == ActionResult.SUCCESS && !ranged) {
            emit(CombatAudioEvent.Kind.SWORD_SWING);
            addTrace(CombatGeometry.point(victim).sub(CombatGeometry.point(player)).angleDeg(),
                    player.getEffectiveStats().getTotalAttackRange(), 45f, false);
        }
        return result;
    }

    public ActionResult requestSkill(WorldPoint aim) {
        if (aim == null || !Float.isFinite(aim.x()) || !Float.isFinite(aim.y())) return ActionResult.BLOCKED;
        Vector2 direction = new Vector2(aim.x(), aim.y()).sub(CombatGeometry.point(player));
        if (!direction.isZero(.00001f)) { lastAim.set(direction).nor(); if (!isDashing()) survival.face(lastAim); }
        return skill.tryCast(context(), new Position(lastAim.x, lastAim.y));
    }

    public SkillPreviewSnapshot preview(WorldPoint aim) {
        if (aim == null || !Float.isFinite(aim.x()) || !Float.isFinite(aim.y())) return null;
        var origin = CombatGeometry.point(player);
        var direction = new Vector2(aim.x(), aim.y()).sub(origin);
        if (!direction.isZero(.00001f)) { lastAim.set(direction).nor(); if (!isDashing()) survival.face(lastAim); }
        var end = new Vector2(lastAim).scl(skillDefinition.range).add(origin);
        var wall = collision.castSegment(origin, end, skillDefinition.radius);
        wall.ifPresent(hit -> end.set(hit.x(), hit.y()));
        return new SkillPreviewSnapshot(skillDefinition.speed > 0 ? SkillPreviewSnapshot.Shape.LINE : SkillPreviewSnapshot.Shape.CONE,
                new WorldPoint(origin.x, origin.y), new WorldPoint(end.x, end.y), lastAim.angleDeg(),
                skillDefinition.range, skillDefinition.radius, skillDefinition.coneDegrees, wall.isPresent());
    }

    @Override public ActionResult skill(CombatEntity caster, Position direction, SkillDefinition definition) {
        if (!canAct() || caster != player || definition != skillDefinition) return ActionResult.BLOCKED;
        Vector2 aim = CombatGeometry.direction(direction);
        if (aim == null) return ActionResult.BLOCKED;
        if (time + .000001f < nextSkillAt) return ActionResult.ON_COOLDOWN;
        if (player.getVitals().getMana() < definition.mana) return ActionResult.NOT_ENOUGH_MANA;
        if (definition.speed > 0 && !projectiles.canSpawn()) return ActionResult.BLOCKED;
        long attackId = ++sequence;
        float coefficient = definition.coefficient * player.getSkillDamageMultiplier();
        if (definition.speed > 0) {
            projectiles.launch(player, attackId, aim, definition.speed, definition.radius, definition.range,
                    coefficient, definition.type, time, true);
        } else {
            if (definition == SkillDefinition.ASH_CLEAVE) {
                ashCleaveAttackIds.add(attackId);
            }
            for (CombatEntity target : entities.values()) {
                if (target.getTeam() == player.getTeam() || target.getVitals().isDead()) continue;
                if (CombatGeometry.inCone(player, target, aim, definition.range, definition.coneDegrees)
                        && collision.castSegment(CombatGeometry.point(player), CombatGeometry.point(target), 0).isEmpty())
                    damage.queueDamage(DamageEvent.snapshot(player, target.getId(), attackId, coefficient, definition.type, time));
            }
            addTrace(aim.angleDeg(), definition.range, definition.coneDegrees, true);
        }
        player.getVitals().modifyMana(-definition.mana, player.getBaseStats().getMaxMana());
        nextSkillAt = time + definition.cooldown;
        visuals.action("skill", time, definition.speed > 0 ? .24f : .20f);
        if (!(player instanceof MeleeEntity)) survival.applyCastSlow(time);
        emit(definition.speed > 0 ? CombatAudioEvent.Kind.PRIMORDIAL_FLAME : CombatAudioEvent.Kind.ASH_CLEAVE);
        return ActionResult.SUCCESS;
    }

    public void update(float delta, float simulationTime) {
        if (!available() || delta <= 0) return;
        if (!Float.isFinite(delta) || !Float.isFinite(simulationTime) || simulationTime < time)
            throw new IllegalArgumentException("Invalid combat clock");
        float previous = time; time = simulationTime;
        visuals.update(time);
        survival.update(previous, time);
        if (basic.update(time)) emit(CombatAudioEvent.Kind.MAGE_BOLT);
        if (enemiesAI != null) enemiesAI.update(previous, time);
        projectiles.update(previous, time);
        if (hazardStates != null) hazardDamage.applyActiveHazards(hazardStates.get(), time, List.of(player));
        damage.processCombatTick(context(), entities);
        traces.removeIf(trace -> trace.expiresAt <= time);
    }

    public ActionResult requestDash(Vector2 direction) {
        if (!available()) return ActionResult.BLOCKED;
        ActionResult result = survival.startDash(direction, time);
        if (result == ActionResult.SUCCESS) {
            basic.cancel(); visuals.cancelAction(); traces.removeIf(trace -> !trace.skill()); emit(CombatAudioEvent.Kind.DASH);
        }
        return result;
    }

    public void move(Vector2 direction, float delta) { if (available()) survival.move(direction, time, delta); }

    /** Updates facing from post-clear movement without advancing combat clock or resources. */
    public void updateFacing(Vector2 direction) {
        if (closed || player.getVitals().isDead() || direction == null
                || !Float.isFinite(direction.x) || !Float.isFinite(direction.y)
                || direction.isZero(.00001f)) {
            return;
        }
        survival.face(direction);
        lastAim.set(survival.facing());
    }

    public void queueDamage(DamageEvent event) { if (available()) damage.queueDamage(event); }
    public boolean canAct() { return available() && !survival.dashing(time); }
    public boolean isDashing() { return available() && survival.dashing(time); }
    public boolean isInvulnerable() { return available() && survival.invulnerable(time); }
    public boolean canUsePotion() { return available() && survival.potionReady(time); }
    public void potionUsed() { survival.potionUsed(time); }
    public int dashStaminaCost() { return survival.dashStaminaCost(); }
    public float dashRemaining() { return survival.dashRemaining(time); }
    public float potionRemaining() { return survival.potionRemaining(time); }
    public Vector2 facing() { return survival.facing(); }
    public CombatCarryover snapshot() { return survival.snapshot(time, basicRemaining(), skillRemaining()); }

    public void restore(CombatCarryover state) {
        if (state == null) return;
        if (time != 0) throw new IllegalStateException("Restore only before simulation");
        survival.restore(state); lastAim.set(survival.facing()); basic.restore(state.attack()); nextSkillAt = state.skill();
    }

    private boolean available() { return !closed && enabled.getAsBoolean() && !player.getVitals().isDead(); }
    private void emit(CombatAudioEvent.Kind kind) { audio.accept(new CombatAudioEvent(roomId, "action:" + (++sequence), kind)); }

    private void addTrace(float angle, float range, float cone, boolean skill) {
        traces.add(new Trace(player.getPosition().getX(), player.getPosition().getY(), angle, range, cone, time + (skill ? .20f : .12f), skill));
    }

    public void setAudioEventListener(Consumer<CombatAudioEvent> listener) { audio = listener; }
    public void addHitEventListener(Consumer<CombatHitEvent> listener) { hitListeners.add(Objects.requireNonNull(listener)); }
    public void removeHitEventListener(Consumer<CombatHitEvent> listener) { hitListeners.remove(listener); }
    public CombatVisualState visuals() { return visuals; }
    public Skill skill() { return skill; }
    public float skillRemaining() { return Math.max(0, nextSkillAt - time); }
    public float basicRemaining() { return basic.remaining(time); }
    public boolean skillReady() { return canAct() && skillRemaining() == 0 && player.getVitals().getMana() >= skillDefinition.mana; }
    public List<RoomProjectiles.View> projectiles() { return projectiles.views(); }
    public RoomProjectiles.PoolStats poolStats() { return projectiles.stats(); }
    public List<Trace> traces() { return List.copyOf(traces); }

    public void stop() {
        if (enemiesAI != null) enemiesAI.stop();
        hazardDamage.clear();
        ashCleaveAttackIds.clear();
        survival.stop(time);
        basic.cancel();
        projectiles.clear();
        damage.clear();
        traces.clear();
        visuals.clear();
    }

    @Override public void close() {
        if (closed) return;
        stop();
        closed = true;
        if (enemiesAI != null) enemiesAI.close();
        projectiles.close();
        audio = ignored -> {};
        hitListeners.clear();
    }
}