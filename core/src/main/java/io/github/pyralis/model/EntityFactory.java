package io.github.pyralis.model;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Creates enemies from C's balance definitions on B's shared combat model. */
public final class EntityFactory {
    private static final AtomicLong ID_GENERATOR = new AtomicLong(1000L);

    /** Phase 4 C4.1 / B4.1: +10% effective HP multiplier for normal mobs only, rounded once. */
    public static final double NORMAL_MOB_HP_TRIAL_MULTIPLIER = 1.1;
    public static final float MIN_CLUSTER_SPACING = 0.8f;
    public static final float MIN_PLAYER_SPAWN_CLEARANCE = 4.0f;

    public record SpawnSpec(String definitionId, float x, float y) {}

    /** Deterministic cluster slot specification handed off to A (A4.1) and verified by C4.2. */
    public record ClusterSlot(String spawnId, int clusterIndex, float x, float y) {}

    /**
     * 9 deterministic spawn points organized into 3 tactical clusters (slots 1..9):
     * - Cluster 1 (West-North): enemy-01, enemy-02, enemy-07
     * - Cluster 2 (Center-South): enemy-03, enemy-04, enemy-08
     * - Cluster 3 (East-North): enemy-05, enemy-06, enemy-09
     * This ordering guarantees 2-3 mobs per cluster for every Phase 4 count: 7 (3+2+2), 8 (3+3+2), 9 (3+3+3).
     * Every point has >= 2.0 tile pairwise spacing (>= 0.8), >= 8.0 tile clearance from player-start (3.5, 10.5),
     * and full 3x3 open tile buffer on both normal-l-pairs and normal-four-bars.
     */
    private static final List<ClusterSlot> NORMAL_ROOM_CLUSTER_SLOTS = List.of(
            new ClusterSlot("enemy-01", 1, 11.5f, 11.5f),
            new ClusterSlot("enemy-02", 1, 13.5f, 12.5f),
            new ClusterSlot("enemy-03", 2, 15.5f, 7.5f),
            new ClusterSlot("enemy-04", 2, 17.5f, 8.5f),
            new ClusterSlot("enemy-05", 3, 26.5f, 13.5f),
            new ClusterSlot("enemy-06", 3, 28.5f, 14.5f),
            new ClusterSlot("enemy-07", 1, 13.5f, 10.5f),
            new ClusterSlot("enemy-08", 2, 17.5f, 6.5f),
            new ClusterSlot("enemy-09", 3, 26.5f, 15.5f)
    );

    private EntityFactory() {}

    public static EnemyCombatEntity createEnemy(String definitionId, int chapter, float x, float y) {
        return createEnemy(ID_GENERATOR.incrementAndGet(), definitionId, chapter, x, y);
    }

    public static EnemyCombatEntity createEnemy(long entityId, String definitionId, int chapter,
                                                float x, float y) {
        EnemyDefinition definition = EnemyDefinition.byId(definitionId);
        int scaledHp = effectiveMaxHp(definition, chapter);
        int scaledAttack = effectiveAttackPower(definition, chapter);

        if (definition.meleeBasicAttack()) {
            return new MeleeEnemy(entityId, definition, scaledHp, scaledAttack, x, y);
        }
        return new RangedEnemy(entityId, definition, scaledHp, scaledAttack, x, y);
    }

    /** Single-rounding effective HP formula shared with B4.1: round(base * chapterFactor * trialFactor). */
    public static int effectiveMaxHp(EnemyDefinition definition, int chapter) {
        if (definition.role() != EnemyRole.NORMAL_MOB) {
            return definition.baseHp();
        }
        double chapterMultiplier = switch (chapter) {
            case 1 -> 1.0;
            case 2 -> 1.25;
            case 3 -> 1.5;
            default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
        };
        return (int) Math.round(definition.baseHp() * chapterMultiplier * NORMAL_MOB_HP_TRIAL_MULTIPLIER);
    }

    public static int effectiveAttackPower(EnemyDefinition definition, int chapter) {
        if (definition.role() != EnemyRole.NORMAL_MOB) {
            return definition.baseDamage();
        }
        double attackMultiplier = switch (chapter) {
            case 1 -> 1.0;
            case 2 -> 1.15;
            case 3 -> 1.3;
            default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
        };
        return (int) Math.round(definition.baseDamage() * attackMultiplier);
    }

    /** Returns the Phase 4 C4.2 deterministic 9-slot cluster layout for normal rooms. */
    public static List<ClusterSlot> getNormalRoomClusterSlots() {
        return NORMAL_ROOM_CLUSTER_SLOTS;
    }

    /** Returns the Phase 4 C4.1 room compositions: C1=7/7/8 (22), C2=7/8/8 (23), C3=8/8/9 (25). */
    public static List<String> getStandardRoomComposition(int chapter, int roomIndexInChapter) {
        return switch (chapter) {
            case 1 -> switch (roomIndexInChapter) {
                // C1_R1 (7): 4 ash_soldier, 3 cinder_archer
                case 1 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "cinder_archer", "ash_soldier");
                // C1_R2 (7): 3 ash_soldier, 4 cinder_archer
                case 2 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "cinder_archer", "cinder_archer");
                // C1_R3 (8): 4 ash_soldier, 4 cinder_archer
                case 3 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer");
                default -> throw new IllegalArgumentException("Normal room index must be 1..3");
            };
            case 2 -> switch (roomIndexInChapter) {
                // C2_R1 (7): 3 ash_soldier, 2 cinder_archer, 2 lost_acolyte
                case 1 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "lost_acolyte", "lost_acolyte");
                // C2_R2 (8): 3 ash_soldier, 3 cinder_archer, 2 lost_acolyte
                case 2 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "lost_acolyte", "lost_acolyte", "cinder_archer");
                // C2_R3 (8): 3 ash_soldier, 2 cinder_archer, 3 lost_acolyte
                case 3 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                default -> throw new IllegalArgumentException("Normal room index must be 1..3");
            };
            case 3 -> switch (roomIndexInChapter) {
                // C3_R1 (8): 3 ash_soldier, 3 cinder_archer, 2 lost_acolyte
                case 1 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "lost_acolyte", "lost_acolyte", "cinder_archer");
                // C3_R2 (8): 3 ash_soldier, 2 cinder_archer, 3 lost_acolyte
                case 2 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                // C3_R3 (9): 3 ash_soldier, 3 cinder_archer, 3 lost_acolyte
                case 3 -> List.of("ash_soldier", "cinder_archer", "ash_soldier", "cinder_archer",
                        "ash_soldier", "cinder_archer", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                default -> throw new IllegalArgumentException("Normal room index must be 1..3");
            };
            default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
        };
    }
}