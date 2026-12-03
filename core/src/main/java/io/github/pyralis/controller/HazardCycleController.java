package io.github.pyralis.controller;

import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.progression.RoomType;
import io.github.pyralis.world.HazardZone;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.WorldPoint;
import com.badlogic.gdx.math.Vector2;
import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bộ điều khiển chu kỳ bẫy 4x4 theo simulation clock (Phase 5 - C5.1).
 * - Chạy tuần tự: WAITING -> WARNING -> ACTIVE -> RECOVERING -> WAITING.
 * - Không phát đòn mỗi frame, không phụ thuộc animation để gây damage.
 * - Không bao giờ chạy trong phòng BOSS; tự dừng khi pause/clear và dọn sạch khi Retry/close.
 */
public final class HazardCycleController {
    /** Nguồn sát thương môi trường tách biệt hoàn toàn với player (id=1) và mob/boss (id>=1000). */
    public static final long ENVIRONMENTAL_SOURCE_ID = -500L;
    private static final long ATTACK_ID_BASE = 900_000L;
    private static final long ATTACK_ID_SLOT_STRIDE = 10_000L;
    private static final float EPSILON = 1e-5f;

    private static final class Entry {
        final int slotIndex;
        final HazardZone initialZone;
        HazardZone zone;
        final float initialWaitDuration;
        HazardStateView.Phase phase;
        float timer;
        float phaseDuration;
        int cycleNumber;

        Entry(int slotIndex, HazardZone zone, float initialWaitDuration) {
            this.slotIndex = slotIndex;
            this.initialZone = zone;
            this.initialWaitDuration = initialWaitDuration;
            reset();
        }

        void reset() {
            zone = initialZone;
            phase = HazardStateView.Phase.WAITING;
            timer = initialWaitDuration;
            phaseDuration = initialWaitDuration;
            cycleNumber = 0;
        }

        long currentAttackId() {
            return cycleNumber <= 0 ? 0L : ATTACK_ID_BASE + (slotIndex * ATTACK_ID_SLOT_STRIDE) + cycleNumber;
        }

        HazardStateView toView(HazardCycleConfig config) {
            float remaining = phase == HazardStateView.Phase.CLOSED ? 0f : Math.max(0f, timer);
            float duration = phase == HazardStateView.Phase.CLOSED ? 0f : phaseDuration;
            float progress = duration <= EPSILON ? 0f : Math.max(0f, Math.min(1f, 1f - remaining / duration));
            return new HazardStateView(
                    zone.id(),
                    zone,
                    phase,
                    cycleNumber,
                    currentAttackId(),
                    remaining,
                    duration,
                    progress,
                    0f,
                    config.rawDamage(),
                    config.damageType()
            );
        }
    }

    private final List<Entry> entries;
    private final HazardCycleConfig config;
    private final long seed;
    private float clockTime;
    private boolean paused;
    private boolean closed;
    private HazardMovementConfig movement;
    private CollisionWorld collision;
    private Supplier<WorldPoint> target;

    /** Explicitly opt in; standalone cycle tests can continue to use stationary hazards. */
    public void connectMovement(HazardMovementConfig movement, CollisionWorld collision,
                                Supplier<WorldPoint> target) {
        Objects.requireNonNull(movement, "movement");
        Objects.requireNonNull(collision, "collision");
        Objects.requireNonNull(target, "target");
        if (movement.retractDuration() > config.recoverDuration()) {
            throw new IllegalArgumentException("Retraction exceeds recovery duration");
        }
        for (Entry entry : entries) movement.validate(entry.initialZone, collision);
        this.movement = movement;
        this.collision = collision;
        this.target = target;
    }

    public HazardCycleController(List<HazardZone> zones, HazardCycleConfig config, long seed) {
        Objects.requireNonNull(zones, "zones");
        this.config = Objects.requireNonNull(config, "config");
        this.seed = seed;
        this.entries = buildEntries(zones, config, seed);
    }

    /**
     * Khởi tạo bộ điều khiển bẫy cho một phòng cụ thể.
     * Phòng BOSS luôn trả về danh sách bẫy rỗng theo quy tắc Phase 5.
     */
    public static HazardCycleController forRoom(RoomDefinition definition, List<HazardZone> zones, long seed) {
        Objects.requireNonNull(definition, "definition");
        int chapter = RoomCatalog.chapterNumber(definition.chapterId());
        HazardCycleConfig config = HazardCycleConfig.forChapter(chapter);
        if (definition.type() == RoomType.BOSS || zones == null || zones.isEmpty()) {
            return new HazardCycleController(List.of(), config, seed);
        }
        return new HazardCycleController(zones, config, seed);
    }

    private static List<Entry> buildEntries(List<HazardZone> zones, HazardCycleConfig config, long seed) {
        if (zones.isEmpty()) {
            return List.of();
        }
        int count = zones.size();
        List<Integer> order = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            order.add(i);
        }
        if (count > 1) {
            // Dùng seed cố định để lệch pha giữa nhiều bẫy, tránh nổ cùng một tick và không random mỗi frame
            Collections.shuffle(order, new Random(seed));
        }

        float[] extraOffsetBySlot = new float[count];
        float staggerStep = config.totalCycleDuration() / count;
        for (int rank = 0; rank < count; rank++) {
            int slot = order.get(rank);
            extraOffsetBySlot[slot] = rank * staggerStep;
        }

        List<Entry> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            HazardZone zone = Objects.requireNonNull(zones.get(i), "hazard zone");
            result.add(new Entry(i, zone, config.waitingDuration() + extraOffsetBySlot[i]));
        }
        return List.copyOf(result);
    }

    /** Cập nhật bằng đồng hồ nội bộ (tiện cho test đơn lẻ hoặc caller không giữ simulationTime riêng). */
    public void update(float delta, HazardTriggerSink sink) {
        if (!Float.isFinite(delta) || delta < 0f) {
            throw new IllegalArgumentException("Invalid hazard delta: " + delta);
        }
        if (closed || paused || delta == 0f || entries.isEmpty()) {
            return;
        }
        update(delta, clockTime + delta, sink);
    }

    /** Cập nhật đồng bộ theo simulationTime của RoomPlaySession / RoomCombatRuntime. */
    public void update(float delta, float simulationTime, HazardTriggerSink sink) {
        if (!Float.isFinite(delta) || delta < 0f) {
            throw new IllegalArgumentException("Invalid hazard delta: " + delta);
        }
        if (!Float.isFinite(simulationTime) || simulationTime < 0f) {
            throw new IllegalArgumentException("Invalid simulationTime: " + simulationTime);
        }
        if (closed || paused || delta == 0f || entries.isEmpty()) {
            return;
        }

        HazardTriggerSink effectiveSink = sink == null ? HazardTriggerSink.NOOP : sink;
        float stepStart = Math.max(0f, simulationTime - delta);
        clockTime = simulationTime;
        WorldPoint targetPosition = movement == null ? null : Objects.requireNonNull(target.get(), "target position");

        for (Entry entry : entries) {
            if (entry.phase == HazardStateView.Phase.CLOSED) {
                continue;
            }
            float remaining = delta;
            float cursorTime = stepStart;
            int guard = 0;
            while (remaining > EPSILON && guard++ < 1024) {
                float step = Math.min(remaining, Math.max(0f, entry.timer));
                float movingTime = entry.phase == HazardStateView.Phase.WAITING ? step : 0f;
                if (movement != null && entry.phase == HazardStateView.Phase.RECOVERING) {
                    float elapsed = entry.phaseDuration - entry.timer;
                    movingTime = Math.max(0f, elapsed + step - Math.max(elapsed, movement.retractDuration()));
                }
                if (movement != null && movingTime > 0) move(entry, targetPosition, movingTime);
                entry.timer -= step;
                remaining -= step;
                cursorTime += step;
                if (entry.timer <= EPSILON) {
                    advancePhase(entry, cursorTime, effectiveSink);
                }
            }
        }
    }

    private void move(Entry entry, WorldPoint targetPosition, float delta) {
        HazardZone zone = entry.zone;
        float desiredX = Math.max(movement.minX(), Math.min(movement.maxX() - zone.width(),
                targetPosition.x() - zone.width() / 2));
        float desiredY = Math.max(movement.minY(), Math.min(movement.maxY() - zone.height(),
                targetPosition.y() - zone.height() / 2));
        Vector2 displacement = new Vector2(desiredX - zone.x(), desiredY - zone.y());
        displacement.limit(movement.speed() * delta);
        // Swept footprint collision: cannot tunnel through a wall even with a large delta.
        Vector2 allowed = collision.resolveMovement(zone.bounds(), displacement);
        entry.zone = new HazardZone(zone.id(), zone.x() + allowed.x, zone.y() + allowed.y,
                zone.width(), zone.height());
    }

    private void advancePhase(Entry entry, float eventTime, HazardTriggerSink sink) {
        switch (entry.phase) {
            case WAITING -> {
                entry.cycleNumber++;
                entry.phase = HazardStateView.Phase.WARNING;
                entry.phaseDuration = config.warningDuration();
                entry.timer = config.warningDuration();
                sink.onWarningStarted(entry.zone, entry.cycleNumber, config.warningDuration(), eventTime);
            }
            case WARNING -> {
                entry.phase = HazardStateView.Phase.ACTIVE;
                entry.phaseDuration = config.activeDuration();
                entry.timer = config.activeDuration();
                sink.onActiveStarted(
                        entry.zone,
                        entry.cycleNumber,
                        entry.currentAttackId(),
                        config.activeDuration(),
                        config.rawDamage(),
                        config.damageType(),
                        eventTime
                );
            }
            case ACTIVE -> {
                long finishedAttackId = entry.currentAttackId();
                entry.phase = HazardStateView.Phase.RECOVERING;
                entry.phaseDuration = config.recoverDuration();
                entry.timer = config.recoverDuration();
                sink.onActiveEnded(entry.zone, entry.cycleNumber, finishedAttackId, eventTime);
            }
            case RECOVERING -> {
                entry.phase = HazardStateView.Phase.WAITING;
                entry.phaseDuration = config.waitingDuration();
                entry.timer = config.waitingDuration();
            }
            case CLOSED -> {}
        }
    }

    /** Dừng/tiếp tục chu kỳ khi Pause, mở Shop hoặc đọc Truyện (D5.1). */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /** Đóng toàn bộ bẫy ngay lập tức khi phòng đã clear (D5.1). Không phát thêm sự kiện gây damage. */
    public void deactivateOnRoomClear() {
        close();
    }

    /** Dọn sạch trạng thái bẫy khi kết thúc/đổi phòng (D5.1). */
    public void close() {
        closed = true;
        for (Entry entry : entries) {
            entry.phase = HazardStateView.Phase.CLOSED;
            entry.timer = 0f;
            entry.phaseDuration = 0f;
        }
    }

    /** Khôi phục trạng thái sạch ban đầu theo đúng seed khi Retry (D5.1). */
    public void reset() {
        closed = false;
        paused = false;
        clockTime = 0f;
        for (Entry entry : entries) {
            entry.reset();
        }
    }

    public List<HazardStateView> views() {
        if (entries.isEmpty()) {
            return List.of();
        }
        List<HazardStateView> result = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            result.add(entry.toView(config));
        }
        return List.copyOf(result);
    }

    public boolean hasActiveHazard() {
        for (Entry entry : entries) {
            if (entry.phase == HazardStateView.Phase.ACTIVE) {
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isClosed() {
        return closed;
    }

    public long seed() {
        return seed;
    }

    public HazardCycleConfig config() {
        return config;
    }
}
