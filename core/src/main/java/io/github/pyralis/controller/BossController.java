package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.DamageType;
import io.github.pyralis.world.NavigationMap;

public class BossController {
    public enum BossState { TELEGRAPH, ATTACK, RECOVER, DEAD }

    // Thông số chuẩn Mục 4.3
    private static final float PHASE1_TELEGRAPH = 0.70f;
    private static final float PHASE1_RECOVER = 0.90f;
    private static final float PHASE2_TELEGRAPH = 0.55f;
    private static final float PHASE2_RECOVER = 0.70f;

    private static final float DASH_SPEED = 12.5f;
    private static final float DASH_MAX_DURATION = 0.40f; // 12.5 * 0.40 = 5.0 tile
    private static final float BOSS_PROJECTILE_SPEED = 5.0f;
    private static final float BOSS_PROJECTILE_RANGE = 10.0f;
    private static final float BOSS_PROJECTILE_RADIUS = 0.16f;

    private final CombatEntity boss;
    private BossState state = BossState.TELEGRAPH;
    private boolean phase2 = false;
    private int patternIndex = 0;

    private float stateTimer = PHASE1_TELEGRAPH;
    private final Vector2 lockedAimDir = new Vector2(1f, 0f);

    // Trạng thái lao (Dash)
    private boolean dashing = false;
    private float dashTimer = 0f;
    private int activeDashDamage = 0;
    private boolean dashHitPlayerThisCast = false;

    public BossController(CombatEntity boss) {
        this.boss = boss;
        this.boss.setProvoked(true); // Boss hành động ngay sau đếm ngược vào phòng (Mục 4.4)
    }

    public void update(
            float delta,
            Vector2 playerPos,
            NavigationMap map,
            EnemyAttackSink attackSink
    ) {
        if (!boss.isAlive()) {
            state = BossState.DEAD;
            return;
        }

        // Kiểm tra chuyển Phase 2 một lần khi HP <= 50% (Mục 4.3)
        if (!phase2 && boss.getHp() * 2 <= boss.getMaxHp()) {
            phase2 = true;
        }

        switch (state) {
            case TELEGRAPH -> {
                // Cập nhật hướng ngắm trong lúc báo đòn và khóa ở cuối thời gian báo đòn (Mục 4.3)
                Vector2 toPlayer = new Vector2(playerPos).sub(boss.getPosition());
                if (toPlayer.len2() > 0.0001f) {
                    lockedAimDir.set(toPlayer).nor();
                }
                stateTimer -= delta;
                if (stateTimer <= 0f) {
                    state = BossState.ATTACK;
                    startCurrentPattern(playerPos, attackSink);
                }
            }

            case ATTACK -> {
                if (dashing) {
                    updateDash(delta, playerPos, map, attackSink);
                } else {
                    transitionToRecover();
                }
            }

            case RECOVER -> {
                stateTimer -= delta;
                if (stateTimer <= 0f) {
                    advancePatternIndex();
                    state = BossState.TELEGRAPH;
                    stateTimer = getTelegraphDuration();
                }
            }

            case DEAD -> {}
        }
    }

    private void startCurrentPattern(Vector2 playerPos, EnemyAttackSink sink) {
        switch (boss.getDefinitionId()) {
            case "warden" -> { // Vệ Binh Cổng Tro: Chém quạt 16 VL -> Lao 20 VL
                if (patternIndex == 0) {
                    sink.onConeAttack(boss, new Vector2(lockedAimDir), 90f, 2.2f, 16, DamageType.PHYSICAL);
                    transitionToRecover();
                } else {
                    beginDash(20);
                }
            }
            case "priest" -> { // Tư Tế Giam Hồn: Quạt 3 viên x12 Phép -> Vòng 8 viên x10 Phép
                if (patternIndex == 0) {
                    spawnFanProjectiles(sink, 3, 15f, 12, DamageType.MAGICAL);
                } else {
                    spawnRingProjectiles(sink, 8, 10, DamageType.MAGICAL);
                }
                transitionToRecover();
            }
            case "old_king" -> { // Ý Thức Vua Cũ: Quạt 5 viên x12 Phép -> Lao 22 VL -> Vòng 8 viên x10 Phép
                if (patternIndex == 0) {
                    spawnFanProjectiles(sink, 5, 15f, 12, DamageType.MAGICAL);
                    transitionToRecover();
                } else if (patternIndex == 1) {
                    beginDash(22);
                } else {
                    spawnRingProjectiles(sink, 8, 10, DamageType.MAGICAL);
                    transitionToRecover();
                }
            }
            default -> throw new IllegalStateException("Unsupported boss id: " + boss.getDefinitionId());
        }
    }

    private void beginDash(int rawPhysicalDamage) {
        this.dashing = true;
        this.dashTimer = DASH_MAX_DURATION;
        this.activeDashDamage = rawPhysicalDamage;
        this.dashHitPlayerThisCast = false;
    }

    private void updateDash(float delta, Vector2 playerPos, NavigationMap map, EnemyAttackSink sink) {
        float stepTime = Math.min(delta, dashTimer);
        dashTimer -= stepTime;

        // Quét đoạn chia nhỏ để không xuyên tường ở tốc 12.5 tile/s (Mục 4.3 & 10.3)
        int subSteps = Math.max(1, (int) Math.ceil((DASH_SPEED * stepTime) / 0.15f));
        float subDelta = stepTime / subSteps;

        for (int i = 0; i < subSteps; i++) {
            float nextX = boss.getPosition().x + lockedAimDir.x * DASH_SPEED * subDelta;
            float nextY = boss.getPosition().y + lockedAimDir.y * DASH_SPEED * subDelta;

            // Chạm tường thì dừng và chuyển sang nghỉ sớm (Mục 4.3)
            if (!map.canFitAt(nextX, nextY, boss.getHitboxSize())) {
                dashing = false;
                transitionToRecover();
                return;
            }
            boss.getPosition().set(nextX, nextY);

            // Mỗi lần lao gây sát thương tối đa 1 lần lên người chơi (Mục 4.3)
            float hitDistance = (boss.getHitboxSize() * 0.5f) + 0.3f;
            if (!dashHitPlayerThisCast && boss.getPosition().dst(playerPos) <= hitDistance) {
                dashHitPlayerThisCast = true;
                sink.onDashImpact(boss, activeDashDamage, DamageType.PHYSICAL);
            }
        }

        if (dashTimer <= 0f) {
            dashing = false;
            transitionToRecover();
        }
    }

    private void spawnFanProjectiles(EnemyAttackSink sink, int count, float stepAngleDeg, int rawDamage, DamageType type) {
        float baseAngleRad = (float) Math.atan2(lockedAimDir.y, lockedAimDir.x);
        float startOffsetDeg = -stepAngleDeg * (count - 1) * 0.5f;
        for (int i = 0; i < count; i++) {
            float angleRad = baseAngleRad + (float) Math.toRadians(startOffsetDeg + i * stepAngleDeg);
            Vector2 dir = new Vector2((float) Math.cos(angleRad), (float) Math.sin(angleRad));
            sink.onSpawnProjectile(
                    boss, boss.getPosition(), dir,
                    BOSS_PROJECTILE_SPEED, BOSS_PROJECTILE_RANGE, BOSS_PROJECTILE_RADIUS,
                    rawDamage, type
            );
        }
    }

    private void spawnRingProjectiles(EnemyAttackSink sink, int count, int rawDamage, DamageType type) {
        float stepDeg = 360f / count;
        for (int i = 0; i < count; i++) {
            float angleRad = (float) Math.toRadians(i * stepDeg);
            Vector2 dir = new Vector2((float) Math.cos(angleRad), (float) Math.sin(angleRad));
            sink.onSpawnProjectile(
                    boss, boss.getPosition(), dir,
                    BOSS_PROJECTILE_SPEED, BOSS_PROJECTILE_RANGE, BOSS_PROJECTILE_RADIUS,
                    rawDamage, type
            );
        }
    }

    private void transitionToRecover() {
        this.state = BossState.RECOVER;
        this.stateTimer = getRecoverDuration();
    }

    private void advancePatternIndex() {
        int maxPatterns = "old_king".equals(boss.getDefinitionId()) ? 3 : 2;
        patternIndex = (patternIndex + 1) % maxPatterns;
    }

    public float getTelegraphDuration() {
        return phase2 ? PHASE2_TELEGRAPH : PHASE1_TELEGRAPH;
    }

    public float getRecoverDuration() {
        return phase2 ? PHASE2_RECOVER : PHASE1_RECOVER;
    }

    public boolean isPhase2() { return phase2; }
    public BossState getState() { return state; }
    public int getPatternIndex() { return patternIndex; }
    public Vector2 getLockedAimDir() { return new Vector2(lockedAimDir); }
}