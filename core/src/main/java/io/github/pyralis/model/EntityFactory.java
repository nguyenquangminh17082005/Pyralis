package io.github.pyralis.model;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class EntityFactory {
    private static final AtomicLong ID_GENERATOR = new AtomicLong(1000L);

    public record SpawnSpec(String definitionId, float x, float y) {}

    private EntityFactory() {}

    public static CombatEntity createEnemy(String definitionId, int chapter, float x, float y) {
        return createEnemy(ID_GENERATOR.incrementAndGet(), definitionId, chapter, x, y);
    }

    public static CombatEntity createEnemy(long entityId, String definitionId, int chapter, float x, float y) {
        EnemyDefinition def = EnemyDefinition.byId(definitionId);

        int scaledHp = def.baseHp();
        int scaledDamage = def.baseDamage();

        // Chỉ nhân hệ số chapter cho quái thường, làm tròn 1 lần (Mục 4.2 & 4.3)
        if (def.role() == EnemyRole.NORMAL_MOB) {
            float hpMult = switch (chapter) {
                case 1 -> 1.0f;
                case 2 -> 1.25f;
                case 3 -> 1.50f;
                default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
            };
            float dmgMult = switch (chapter) {
                case 1 -> 1.0f;
                case 2 -> 1.15f;
                case 3 -> 1.30f;
                default -> throw new IllegalArgumentException("Invalid chapter: " + chapter);
            };
            scaledHp = Math.round(def.baseHp() * hpMult);
            scaledDamage = Math.round(def.baseDamage() * dmgMult);
        }

        if (def.meleeBasicAttack()) {
            return new MeleeEntity(
                    entityId, def.id(), def.displayName(), def.role(),
                    scaledHp, scaledDamage, def.basicDamageType(),
                    def.armor(), def.magicResist(), def.moveSpeed(),
                    def.attackRange(), def.hitboxSize(), x, y
            );
        }
        return new RangedEntity(
                entityId, def.id(), def.displayName(), def.role(),
                scaledHp, scaledDamage, def.basicDamageType(),
                def.armor(), def.magicResist(), def.moveSpeed(),
                def.attackRange(), def.hitboxSize(), x, y
        );
    }

    /**
     * Danh sách thành phần quái mẫu 6-7 con/phòng thường theo Mục 4.2.
     */
    public static List<String> getStandardRoomComposition(int chapter, int roomIndexInChapter) {
        if (chapter == 1) {
            return switch (roomIndexInChapter) {
                case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer"); // 6
                case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer"); // 7
                case 3 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "cinder_archer"); // 7
                default -> throw new IllegalArgumentException("Normal room index must be 1..3");
            };
        }
        // Chapter 2 & Chapter 3 (Mục 4.2)
        return switch (roomIndexInChapter) {
            case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "lost_acolyte"); // 6
            case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte"); // 7
            case 3 -> List.of("ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte"); // 7
            default -> throw new IllegalArgumentException("Normal room index must be 1..3");
        };
    }
}