package io.github.pyralis.progression;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * D5 (Option 4x4 Trap): Quan ly vong doi bay 4x4 theo phien phong (RoomSession).
 * - Chi chay dong ho va gay sat thuong khi RoomState == ACTIVE va khong pause.
 * - Dong bang tuc thi khi Pause / Shop / Truyen / Loading (khong chay bu).
 * - Tu dong vo hieu hoa (DISARMED) khi phong clear (PORTAL_READY / STORY) hoac FAILED.
 * - Don sach (DISPOSED) khi Retry / doi phong / dispose(), khong phat damage hay am thanh muon.
 */
public final class RoomHazardLifecycle {
    public static final float MAX_FIXED_STEP_SECONDS = 0.1f;

    public enum HazardPhase {
        IDLE,
        TELEGRAPH,
        ACTIVE,
        DISARMED,
        DISPOSED
    }

    public enum HazardEventType {
        TELEGRAPH_STARTED,
        ACTIVATED,
        DEACTIVATED,
        DAMAGE_APPLIED,
        DISARMED,
        DISPOSED
    }

    public record HazardEvent(
        String roomInstanceId,
        String hazardId,
        HazardEventType type,
        long targetEntityId,
        int damage,
        int cycleId
    ) {}

    public record TargetHitbox(
        long entityId,
        boolean isPlayer,
        boolean alive,
        boolean invulnerable,
        float x,
        float y,
        float width,
        float height
    ) {}

    public record HazardDamageHit(
        String hazardId,
        long targetEntityId,
        int damage,
        int cycleId
    ) {}

    public record HazardSnapshot(
        String id,
        String kind,
        int tileX,
        int tileY,
        int widthTiles,
        int heightTiles,
        float worldX,
        float worldY,
        float worldWidth,
        float worldHeight,
        HazardPhase phase,
        float phaseProgress,
        int damagePerTick,
        int cycleId
    ) {}

    private static final class TrapRuntime {
        final HazardZone4x4 zone;
        HazardPhase phase = HazardPhase.IDLE;
        float elapsedInPhase = 0f;
        float currentIdleDuration;
        int cycleId = 0;
        final Map<Long, Float> targetCooldowns = new HashMap<>();

        TrapRuntime(HazardZone4x4 zone) {
            this.zone = zone;
            this.currentIdleDuration = zone.idleSeconds() + zone.initialDelaySeconds();
        }
    }

    private final String roomInstanceId;
    private final List<TrapRuntime> traps;
    private final List<HazardEvent> eventQueue = new ArrayList<>();
    private boolean disarmed = false;
    private boolean disposed = false;

    public RoomHazardLifecycle(RoomSession roomSession, List<HazardZone4x4> zones) {
        Objects.requireNonNull(roomSession, "roomSession cannot be null");
        Objects.requireNonNull(zones, "zones cannot be null");
        this.roomInstanceId = roomSession.getRoomInstanceId();
        List<TrapRuntime> list = new ArrayList<>(zones.size());
        for (HazardZone4x4 zone : zones) {
            list.add(new TrapRuntime(Objects.requireNonNull(zone, "zone cannot be null")));
        }
        this.traps = list;
    }

    public String getRoomInstanceId() {
        return roomInstanceId;
    }

    public boolean isDisarmed() {
        return disarmed;
    }

    public boolean isDisposed() {
        return disposed;
    }

    public List<HazardDamageHit> step(
        float dt,
        RoomSession room,
        boolean paused,
        List<TargetHitbox> targets
    ) {
        if (disposed || room == null || !roomInstanceId.equals(room.getRoomInstanceId())) {
            return List.of();
        }
        if (dt < 0f || !Float.isFinite(dt)) {
            throw new IllegalArgumentException("dt must be finite and non-negative");
        }

        RoomState state = room.getState();
        if (state == RoomState.DISPOSED) {
            dispose();
            return List.of();
        }
        if (state == RoomState.PORTAL_READY || state == RoomState.STORY || state == RoomState.FAILED) {
            disarmAll();
            return List.of();
        }
        if (state != RoomState.ACTIVE || paused || disarmed) {
            // Dong bang hoan toan khi Loading / Pause / Shop / mat focus
            return List.of();
        }

        float clampedDt = Math.min(dt, MAX_FIXED_STEP_SECONDS);
        List<TargetHitbox> safeTargets = (targets != null) ? targets : List.of();
        List<HazardDamageHit> hits = new ArrayList<>();

        for (TrapRuntime trap : traps) {
            advanceTrap(trap, clampedDt);
            if (trap.phase == HazardPhase.ACTIVE) {
                evaluateHits(trap, clampedDt, safeTargets, hits);
            }
        }

        return Collections.unmodifiableList(hits);
    }

    private void advanceTrap(TrapRuntime trap, float dt) {
        float remaining = dt;
        int guard = 0;
        while (remaining > 0f && guard++ < 8) {
            if (trap.phase == HazardPhase.IDLE) {
                float duration = trap.currentIdleDuration;
                float needed = duration - trap.elapsedInPhase;
                if (remaining >= needed) {
                    remaining -= Math.max(0f, needed);
                    trap.phase = HazardPhase.TELEGRAPH;
                    trap.elapsedInPhase = 0f;
                    trap.currentIdleDuration = trap.zone.idleSeconds();
                    trap.cycleId++;
                    eventQueue.add(new HazardEvent(
                        roomInstanceId, trap.zone.id(), HazardEventType.TELEGRAPH_STARTED, 0L, 0, trap.cycleId
                    ));
                } else {
                    trap.elapsedInPhase += remaining;
                    remaining = 0f;
                }
            } else if (trap.phase == HazardPhase.TELEGRAPH) {
                float needed = trap.zone.telegraphSeconds() - trap.elapsedInPhase;
                if (remaining >= needed) {
                    remaining -= Math.max(0f, needed);
                    trap.phase = HazardPhase.ACTIVE;
                    trap.elapsedInPhase = 0f;
                    trap.targetCooldowns.clear();
                    eventQueue.add(new HazardEvent(
                        roomInstanceId, trap.zone.id(), HazardEventType.ACTIVATED, 0L, 0, trap.cycleId
                    ));
                } else {
                    trap.elapsedInPhase += remaining;
                    remaining = 0f;
                }
            } else if (trap.phase == HazardPhase.ACTIVE) {
                float needed = trap.zone.activeSeconds() - trap.elapsedInPhase;
                if (remaining >= needed) {
                    remaining -= Math.max(0f, needed);
                    trap.phase = HazardPhase.IDLE;
                    trap.elapsedInPhase = 0f;
                    trap.targetCooldowns.clear();
                    eventQueue.add(new HazardEvent(
                        roomInstanceId, trap.zone.id(), HazardEventType.DEACTIVATED, 0L, 0, trap.cycleId
                    ));
                } else {
                    trap.elapsedInPhase += remaining;
                    remaining = 0f;
                }
            } else {
                break;
            }
        }
    }

    private void evaluateHits(
        TrapRuntime trap,
        float dt,
        List<TargetHitbox> targets,
        List<HazardDamageHit> hitsOut
    ) {
        // Giam cooldown cua tung entity dang bi theo doi
        Iterator<Map.Entry<Long, Float>> it = trap.targetCooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Float> entry = it.next();
            float next = entry.getValue() - dt;
            if (next <= 0f) {
                it.remove();
            } else {
                entry.setValue(next);
            }
        }

        for (TargetHitbox target : targets) {
            if (target == null || !target.alive() || target.invulnerable()) {
                continue;
            }
            if (!target.isPlayer() && !trap.zone.affectsEnemies()) {
                continue;
            }
            boolean inside = trap.zone.overlapsRect(target.x(), target.y(), target.width(), target.height());
            if (!inside) {
                trap.targetCooldowns.remove(target.entityId());
                continue;
            }
            if (!trap.targetCooldowns.containsKey(target.entityId())) {
                int dmg = trap.zone.damagePerTick();
                hitsOut.add(new HazardDamageHit(trap.zone.id(), target.entityId(), dmg, trap.cycleId));
                trap.targetCooldowns.put(target.entityId(), trap.zone.hitIntervalSeconds());
                eventQueue.add(new HazardEvent(
                    roomInstanceId, trap.zone.id(), HazardEventType.DAMAGE_APPLIED, target.entityId(), dmg, trap.cycleId
                ));
            }
        }
    }

    public void disarmAll() {
        if (disposed || disarmed) {
            return;
        }
        disarmed = true;
        for (TrapRuntime trap : traps) {
            trap.phase = HazardPhase.DISARMED;
            trap.elapsedInPhase = 0f;
            trap.targetCooldowns.clear();
            eventQueue.add(new HazardEvent(
                roomInstanceId, trap.zone.id(), HazardEventType.DISARMED, 0L, 0, trap.cycleId
            ));
        }
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        disarmed = true;
        eventQueue.clear();
        for (TrapRuntime trap : traps) {
            trap.phase = HazardPhase.DISPOSED;
            trap.elapsedInPhase = 0f;
            trap.targetCooldowns.clear();
        }
    }

    public List<HazardSnapshot> snapshots() {
        List<HazardSnapshot> out = new ArrayList<>(traps.size());
        for (TrapRuntime trap : traps) {
            float progress = switch (trap.phase) {
                case IDLE -> trap.currentIdleDuration > 0f
                    ? Math.min(1f, trap.elapsedInPhase / trap.currentIdleDuration)
                    : 1f;
                case TELEGRAPH -> Math.min(1f, trap.elapsedInPhase / trap.zone.telegraphSeconds());
                case ACTIVE -> Math.min(1f, trap.elapsedInPhase / trap.zone.activeSeconds());
                case DISARMED, DISPOSED -> 0f;
            };
            HazardZone4x4 z = trap.zone;
            out.add(new HazardSnapshot(
                z.id(),
                z.kind(),
                z.tileX(),
                z.tileY(),
                z.widthTiles(),
                z.heightTiles(),
                z.worldX(),
                z.worldY(),
                z.worldWidth(),
                z.worldHeight(),
                trap.phase,
                progress,
                z.damagePerTick(),
                trap.cycleId
            ));
        }
        return Collections.unmodifiableList(out);
    }

    public List<HazardEvent> drainEvents() {
        if (eventQueue.isEmpty()) {
            return List.of();
        }
        List<HazardEvent> drained = List.copyOf(eventQueue);
        eventQueue.clear();
        return drained;
    }
}
