package io.github.pyralis.model;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** Creates enemies from C's balance definitions on B's shared combat model. */
public final class EntityFactory {
    private static final AtomicLong ID_GENERATOR = new AtomicLong(1000L);

    public record SpawnSpec(String definitionId, float x, float y) {}

    private EntityFactory() {}

    public static EnemyCombatEntity createEnemy(String definitionId, int chapter, float x, float y) {
        return createEnemy(ID_GENERATOR.incrementAndGet(), definitionId, chapter, x, y);
    }

    public static EnemyCombatEntity createEnemy(long entityId, String definitionId, int chapter,
                                               float x, float y) {
        EnemyDefinition definition = EnemyDefinition.byId(definitionId);
        int scaledHp = definition.baseHp();
        int scaledAttack = definition.baseDamage();

        if (definition.role() == EnemyRole.NORMAL_MOB) {
            float hpMultiplier = switch (chapter) {
                case 1 -> 1f;
                case 2 -> 1.25f;
                case 3 -> 1.5f;
                default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
            };
            float attackMultiplier = switch (chapter) {
                case 1 -> 1f;
                case 2 -> 1.15f;
                case 3 -> 1.3f;
                default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
            };
            scaledHp = Math.round(definition.baseHp() * hpMultiplier);
            scaledAttack = Math.round(definition.baseDamage() * attackMultiplier);
        }

        if (definition.meleeBasicAttack()) {
            return new MeleeEnemy(entityId, definition, scaledHp, scaledAttack, x, y);
        }
        return new RangedEnemy(entityId, definition, scaledHp, scaledAttack, x, y);
    }

    /** Returns the agreed six/seven enemies for a normal room. */
    public static List<String> getStandardRoomComposition(int chapter, int roomIndexInChapter) {
        if (chapter == 1) {
            return switch (roomIndexInChapter) {
                case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier",
                        "cinder_archer", "cinder_archer");
                case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier",
                        "cinder_archer", "cinder_archer", "cinder_archer");
                case 3 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer",
                        "cinder_archer", "cinder_archer", "cinder_archer");
                default -> throw new IllegalArgumentException("Normal room index must be 1..3");
            };
        }
        return switch (roomIndexInChapter) {
            case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer",
                    "cinder_archer", "lost_acolyte");
            case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer",
                    "cinder_archer", "lost_acolyte", "lost_acolyte");
            case 3 -> List.of("ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer",
                    "cinder_archer", "lost_acolyte", "lost_acolyte");
            default -> throw new IllegalArgumentException("Normal room index must be 1..3");
        };
    }
}
