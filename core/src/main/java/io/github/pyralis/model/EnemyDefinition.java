package io.github.pyralis.model;

public record EnemyDefinition(
        String id,
        String displayName,
        EnemyRole role,
        boolean meleeBasicAttack,
        int baseHp,
        int baseDamage,
        DamageType basicDamageType,
        int armor,
        int magicResist,
        float moveSpeed,
        float attackRange,
        float preferredMinRange,
        float telegraphTime,
        float recoverTime,
        float hitboxSize,
        String storyId
) {
    // 3 Quái thường (Mục 4.2 - Hitbox 0.6x0.6, Giáp/Kháng = 0)
    public static final EnemyDefinition ASH_SOLDIER = new EnemyDefinition(
            "ash_soldier", "Lính Tro", EnemyRole.NORMAL_MOB, true,
            45, 10, DamageType.PHYSICAL, 0, 0,
            2.4f, 1.1f, 0.0f, 0.40f, 0.70f, 0.6f, null
    );

    public static final EnemyDefinition CINDER_ARCHER = new EnemyDefinition(
            "cinder_archer", "Cung Thủ Tàn", EnemyRole.NORMAL_MOB, false,
            35, 9, DamageType.PHYSICAL, 0, 0,
            2.0f, 6.0f, 4.0f, 0.55f, 0.90f, 0.6f, null
    );

    public static final EnemyDefinition LOST_ACOLYTE = new EnemyDefinition(
            "lost_acolyte", "Tu Sĩ Lạc Hồn", EnemyRole.NORMAL_MOB, false,
            40, 12, DamageType.MAGICAL, 0, 0,
            1.8f, 6.5f, 4.0f, 0.65f, 1.00f, 0.6f, null
    );

    // 3 Boss (Mục 4.3 & 11 - Hitbox 1.2x1.2, Báo đòn 0.70s / Nghỉ 0.90s)
    public static final EnemyDefinition WARDEN_BOSS = new EnemyDefinition(
            "warden", "Vệ Binh Cổng Tro", EnemyRole.BOSS, true,
            450, 16, DamageType.PHYSICAL, 10, 5,
            2.4f, 2.2f, 0.0f, 0.70f, 0.90f, 1.2f, "memory_01"
    );

    public static final EnemyDefinition PRIEST_BOSS = new EnemyDefinition(
            "priest", "Tư Tế Giam Hồn", EnemyRole.BOSS, false,
            650, 12, DamageType.MAGICAL, 5, 15,
            2.0f, 6.5f, 4.0f, 0.70f, 0.90f, 1.2f, "memory_02"
    );

    public static final EnemyDefinition OLD_KING_BOSS = new EnemyDefinition(
            "old_king", "Ý Thức Vua Cũ", EnemyRole.BOSS, false,
            900, 22, DamageType.MAGICAL, 15, 15,
            2.2f, 7.0f, 3.5f, 0.70f, 0.90f, 1.2f, "memory_03"
    );

    public static EnemyDefinition byId(String id) {
        return switch (id) {
            case "ash_soldier" -> ASH_SOLDIER;
            case "cinder_archer" -> CINDER_ARCHER;
            case "lost_acolyte" -> LOST_ACOLYTE;
            case "warden" -> WARDEN_BOSS;
            case "priest" -> PRIEST_BOSS;
            case "old_king" -> OLD_KING_BOSS;
            default -> throw new IllegalArgumentException("Unknown enemy definitionId: " + id);
        };
    }
}