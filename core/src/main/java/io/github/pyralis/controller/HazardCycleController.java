package io.github.pyralis.controller;

import com.badlogic.gdx.math.Rectangle;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;
import io.github.pyralis.progression.RoomType;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.HazardZone;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bộ điều khiển chu kỳ bẫy 3x3 theo simulation clock (Phase 5 - C5.1).
 * - Chạy tuần tự: WAITING -> WARNING -> ACTIVE -> RECOVERING -> WAITING.
 * - C2 dùng 3 bẫy 3x3, C3 dùng 4 bẫy 3x3; tối đa 2 bẫy trùng nhịp để không khóa kín cận chiến.
 * - Khi bật WARNING, bẫy tự tìm vị trí 3x3 hợp lệ lệch nhẹ quanh hướng di chuyển của nhân vật.
 */
public final class HazardCycleController {
    /** Nguồn sát thương môi trường tách biệt hoàn toàn với player (id=1) và mob/boss (id>=1000). */
    public static final long ENVIRONMENTAL_SOURCE_ID = -500L;
    public static final int DEFAULT_DYNAMIC_HAZARD_COUNT = 3;
    public static final int CHAPTER3_DYNAMIC_HAZARD_COUNT = 4;
    public static final float HAZARD_SIZE_TILES = 3f;

    private static final long ATTACK_ID_BASE = 900_000L;
    private static final long ATTACK_ID_SLOT_STRIDE = 10_000L;
    private static final float EPSILON = 1e-5f;

    private static final float SIMULTANEOUS_SPAWN_CHANCE = 0.20f;
    private static final int MAX_SIMULTANEOUS_SYNC = 2;
    private static final float MIN_WAIT_FACTOR = 0.55f;
    private static final float MAX_WAIT_FACTOR = 1.45f;
    private static final float MIN_ABSOLUTE_WAIT = 0.45f;
    private static final float MAX_INITIAL_SPREAD = 3.0f;
    private static final float MOVE_LEAD_TILES = 1.4f;

    private static final class Entry {
        final int slotIndex;
        final HazardZone initialZone;
        HazardZone zone;
        HazardStateView.Phase phase;
        float timer;
        float phaseDuration;
        int cycleNumber;

        Entry(int slotIndex, HazardZone initialZone) {
            this.slotIndex = slotIndex;
            this.initialZone = initialZone;
            this.zone = initialZone;
        }

        void reset(float initialWait) {
            zone = initialZone;
            phase = HazardStateView.Phase.WAITING;
            timer = initialWait;
            phaseDuration = initialWait;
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
    private CollisionWorld collision;
    private Random rng;
    private float clockTime;
    private float playerX, playerY;
    private float moveDirX, moveDirY;
    private boolean hasPlayerTracking;
    private boolean paused;
    private boolean closed;

    public HazardCycleController(List<HazardZone> zones, HazardCycleConfig config, long seed) {
        this(zones, config, seed, null, zones == null ? 0 : zones.size());
    }

    public HazardCycleController(List<HazardZone> zones, HazardCycleConfig config, long seed,
                                 CollisionWorld collision, int targetCount) {
        Objects.requireNonNull(zones, "zones");
        this.config = Objects.requireNonNull(config, "config");
        this.seed = seed;
        this.collision = collision;
        this.entries = buildEntries(zones, targetCount);
        reset();
    }

    /** Khởi tạo bẫy 3x3 cho phòng thường (C2: 3 bẫy, C3: 4 bẫy); phòng BOSS luôn rỗng. */
    public static HazardCycleController forRoom(RoomDefinition definition, List<HazardZone> zones, long seed) {
        return forRoom(definition, zones, null, seed);
    }

    /** Khởi tạo bẫy 3x3 có gắn CollisionWorld để tự tìm vị trí hợp lệ quanh nhân vật. */
    public static HazardCycleController forRoom(RoomDefinition definition, List<HazardZone> zones,
                                                CollisionWorld collision, long seed) {
        Objects.requireNonNull(definition, "definition");
        int chapter = RoomCatalog.chapterNumber(definition.chapterId());
        HazardCycleConfig config = HazardCycleConfig.forChapter(chapter);
        if (definition.type() == RoomType.BOSS || zones == null || zones.isEmpty()) {
            return new HazardCycleController(List.of(), config, seed, collision, 0);
        }
        int desired = chapter >= 3 ? CHAPTER3_DYNAMIC_HAZARD_COUNT : DEFAULT_DYNAMIC_HAZARD_COUNT;
        int count = Math.max(desired, zones.size());
        return new HazardCycleController(zones, config, seed, collision, count);
    }

    /** Gắn CollisionWorld sau khi khởi tạo nếu không truyền qua forRoom(...). */
    public void attachCollision(CollisionWorld collision) {
        this.collision = collision;
    }

    /** Cập nhật tọa độ và hướng di chuyển hiện tại của nhân vật để bẫy bám theo khu vực hoạt động. */
    public void updatePlayerMotion(float playerX, float playerY, float moveDirX, float moveDirY) {
        if (!Float.isFinite(playerX) || !Float.isFinite(playerY)) {
            return;
        }
        this.playerX = playerX;
        this.playerY = playerY;
        this.hasPlayerTracking = true;
        if (Float.isFinite(moveDirX) && Float.isFinite(moveDirY)) {
            float lenSq = moveDirX * moveDirX + moveDirY * moveDirY;
            if (lenSq > 1e-6f) {
                float inv = (float) (1.0 / Math.sqrt(lenSq));
                this.moveDirX = moveDirX * inv;
                this.moveDirY = moveDirY * inv;
                return;
            }
        }
        this.moveDirX = 0f;
        this.moveDirY = 0f;
    }

    private static List<Entry> buildEntries(List<HazardZone> zones, int targetCount) {
        if (zones.isEmpty() || targetCount <= 0) {
            return List.of();
        }
        int count = Math.max(targetCount, zones.size());
        List<Entry> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            HazardZone template = Objects.requireNonNull(zones.get(i % zones.size()), "hazard zone");
            String id = i < zones.size() ? template.id() : "hazard-3x3-" + (i + 1);
            HazardZone sized = new HazardZone(id, template.x(), template.y(), HAZARD_SIZE_TILES, HAZARD_SIZE_TILES);
            result.add(new Entry(i, sized));
        }
        return List.copyOf(result);
    }

    /** Cập nhật bằng đồng hồ nội bộ. */
    public void update(float delta, HazardTriggerSink sink) {
        if (!Float.isFinite(delta) || delta < 0f) {
            throw new IllegalArgumentException("Invalid hazard delta: " + delta);
        }
        if (closed || paused || delta == 0f || entries.isEmpty()) {
            return;
        }
        update(delta, clockTime + delta, sink);
    }

    /** Cập nhật kèm tọa độ và hướng chuyển động của nhân vật (dùng trong RoomPlaySession.tick). */
    public void update(float delta, float simulationTime, float playerX, float playerY,
                       float moveDirX, float moveDirY, HazardTriggerSink sink) {
        updatePlayerMotion(playerX, playerY, moveDirX, moveDirY);
        update(delta, simulationTime, sink);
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

        for (Entry entry : entries) {
            if (entry.phase == HazardStateView.Phase.CLOSED) {
                continue;
            }
            float remaining = delta;
            float cursorTime = stepStart;
            int guard = 0;
            while (remaining > EPSILON && guard++ < 1024) {
                float step = Math.min(remaining, Math.max(0f, entry.timer));
                entry.timer -= step;
                remaining -= step;
                cursorTime += step;
                if (entry.timer <= EPSILON) {
                    advancePhase(entry, cursorTime, effectiveSink);
                }
            }
        }
    }

    private void advancePhase(Entry entry, float eventTime, HazardTriggerSink sink) {
        switch (entry.phase) {
            case WAITING -> {
                relocateNearPlayerIfAvailable(entry);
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
                float nextWait = nextRandomWait(entry);
                entry.phase = HazardStateView.Phase.WAITING;
                entry.phaseDuration = nextWait;
                entry.timer = nextWait;
            }
            case CLOSED -> {}
        }
    }

    /**
     * Chọn thời gian chờ cho lần xuất hiện kế tiếp:
     * - 20% cơ hội đồng bộ cùng thời điểm nổ với 1 bẫy khác đang WAITING (tối đa 2 bẫy trùng nhịp).
     * - 80% còn lại lấy ngẫu nhiên trong [0.55x .. 1.45x] waitingDuration để lệch pha tự nhiên.
     */
    private float nextRandomWait(Entry current) {
        if (entries.size() > 1 && rng.nextFloat() < SIMULTANEOUS_SPAWN_CHANCE) {
            List<Float> syncCandidates = new ArrayList<>();
            for (Entry other : entries) {
                if (other == current || other.phase != HazardStateView.Phase.WAITING) {
                    continue;
                }
                if (other.timer >= MIN_ABSOLUTE_WAIT && countWaitingNear(other.timer) < MAX_SIMULTANEOUS_SYNC) {
                    syncCandidates.add(other.timer);
                }
            }
            if (!syncCandidates.isEmpty()) {
                return syncCandidates.get(rng.nextInt(syncCandidates.size()));
            }
        }
        float minWait = Math.max(MIN_ABSOLUTE_WAIT, config.waitingDuration() * MIN_WAIT_FACTOR);
        float maxWait = Math.max(minWait + 0.1f, config.waitingDuration() * MAX_WAIT_FACTOR);
        return minWait + rng.nextFloat() * (maxWait - minWait);
    }

    private int countWaitingNear(float targetTimer) {
        int count = 0;
        for (Entry e : entries) {
            if (e.phase == HazardStateView.Phase.WAITING && Math.abs(e.timer - targetTimer) <= 0.05f) {
                count++;
            }
        }
        return count;
    }

    /**
     * Đặt lại vùng 3x3 quanh khu vực nhân vật đang di chuyển (lệch nhẹ khỏi tâm >= 0.8 tile để dễ lách),
     * đảm bảo không đè tường và hạn chế chồng đè lên các bẫy khác đang cảnh báo/nổ.
     */
    private void relocateNearPlayerIfAvailable(Entry entry) {
        if (collision == null || !hasPlayerTracking) {
            return;
        }
        float anchorX = playerX + moveDirX * MOVE_LEAD_TILES;
        float anchorY = playerY + moveDirY * MOVE_LEAD_TILES;

        int activeOrWarningCount = countVisibleThreatZones(entry);
        float innerMinR = activeOrWarningCount == 0 ? 0.8f : 1.6f;
        float innerMaxR = activeOrWarningCount == 0 ? 2.6f : 5.0f;

        HazardZone picked = sampleValidZone(entry, anchorX, anchorY, innerMinR, innerMaxR, 28, false);
        if (picked == null) {
            picked = sampleValidZone(entry, playerX, playerY, 0.8f, 7.0f, 24, false);
        }
        if (picked == null) {
            picked = sampleValidZone(entry, playerX, playerY, 0.0f, 7.5f, 20, true);
        }
        if (picked != null) {
            entry.zone = picked;
        }
    }

    private HazardZone sampleValidZone(Entry self, float centerX, float centerY,
                                       float minRadius, float maxRadius, int attempts,
                                       boolean allowPartialOverlap) {
        float size = HAZARD_SIZE_TILES;
        Rectangle probe = new Rectangle(0f, 0f, size, size);
        for (int i = 0; i < attempts; i++) {
            float angle = rng.nextFloat() * (float) (Math.PI * 2.0);
            float radius = minRadius + (float) Math.sqrt(rng.nextFloat()) * Math.max(0f, maxRadius - minRadius);
            float cx = centerX + (float) Math.cos(angle) * radius;
            float cy = centerY + (float) Math.sin(angle) * radius;

            float bx = Math.round((cx - size * 0.5f) * 2f) * 0.5f;
            float by = Math.round((cy - size * 0.5f) * 2f) * 0.5f;
            if (bx < 0f || by < 0f) {
                continue;
            }
            probe.set(bx, by, size, size);
            if (collision.isBlocked(probe)) {
                continue;
            }
            if (conflictsWithVisibleHazard(self, probe, allowPartialOverlap)) {
                continue;
            }
            return new HazardZone(self.zone.id(), bx, by, size, size);
        }
        return null;
    }

    private int countVisibleThreatZones(Entry exclude) {
        int count = 0;
        for (Entry other : entries) {
            if (other != exclude && (other.phase == HazardStateView.Phase.WARNING
                    || other.phase == HazardStateView.Phase.ACTIVE)) {
                count++;
            }
        }
        return count;
    }

    private boolean conflictsWithVisibleHazard(Entry self, Rectangle candidate, boolean allowPartialOverlap) {
        float candCx = candidate.x + candidate.width * 0.5f;
        float candCy = candidate.y + candidate.height * 0.5f;
        for (Entry other : entries) {
            if (other == self) {
                continue;
            }
            if (other.phase != HazardStateView.Phase.WARNING && other.phase != HazardStateView.Phase.ACTIVE) {
                continue;
            }
            HazardZone z = other.zone;
            if (!allowPartialOverlap) {
                if (candidate.x + candidate.width > z.x()
                        && candidate.x < z.x() + z.width()
                        && candidate.y + candidate.height > z.y()
                        && candidate.y < z.y() + z.height()) {
                    return true;
                }
            } else {
                float dx = candCx - (z.x() + z.width() * 0.5f);
                float dy = candCy - (z.y() + z.height() * 0.5f);
                if (dx * dx + dy * dy < 2.0f * 2.0f) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Dừng/tiếp tục chu kỳ khi Pause, mở Shop hoặc đọc Truyện (D5.1). */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /** Đóng toàn bộ bẫy ngay lập tức khi phòng đã clear (D5.1). */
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
        rng = new Random(seed);

        float spread = Math.min(MAX_INITIAL_SPREAD, Math.max(1.0f, config.totalCycleDuration() * 0.70f));
        List<Float> chosenInitialWaits = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            float wait;
            if (i == 0) {
                wait = 0.70f + rng.nextFloat() * 0.40f;
            } else if (rng.nextFloat() < SIMULTANEOUS_SPAWN_CHANCE) {
                float candidate = chosenInitialWaits.get(rng.nextInt(chosenInitialWaits.size()));
                int sameCount = 0;
                for (float w : chosenInitialWaits) {
                    if (Math.abs(w - candidate) <= 0.05f) {
                        sameCount++;
                    }
                }
                wait = sameCount < MAX_SIMULTANEOUS_SYNC
                        ? candidate
                        : 0.75f + rng.nextFloat() * spread;
            } else {
                wait = 0.75f + rng.nextFloat() * spread;
            }
            chosenInitialWaits.add(wait);
            entries.get(i).reset(wait);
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