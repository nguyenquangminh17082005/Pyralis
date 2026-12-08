package io.github.pyralis.model;

import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.world.WorldPoint;
import java.util.Locale;
import java.util.Objects;

/** Creates the two playable classes from the common stats and campaign equipment snapshot. */
public final class PlayableCharacterFactory {
    public static final float PLAYER_HITBOX_SIZE = 0.6f;

    private PlayableCharacterFactory() {}

    public static Stats baseStats(String characterId) {
        return switch (normalize(characterId)) {
            case "fighter" -> new Stats(
                    120, 40, 100, 16, true, 3.65f, 1.6f, 1.75f,
                    15, 5, 0.10f, 1.5f, 1.5f, 20);
            case "mage" -> new Stats(
                    85, 100, 80, 12, false, 3.25f, 1.36f, 5.8f,
                    5, 15, 0.10f, 1.5f, 3f, 20);
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
    }

    public static CombatEntity create(CampaignSession campaign, WorldPoint spawn) {
        Objects.requireNonNull(campaign, "campaign");
        Objects.requireNonNull(spawn, "spawn");

        String characterId = normalize(campaign.getCharacterId());
        Stats stats = io.github.pyralis.economy.MetaStats.stats(characterId, campaign.getProfileSnapshot());
        CheckpointDto checkpoint = campaign.getCheckpointSnapshot();
        int hp = stats.getMaxHp();
        int mana = stats.getMaxMana();
        int stamina = stats.getMaxSta();
        if (checkpoint != null && checkpoint.startVitals != null) {
            hp = checkpoint.startVitals.hp;
            mana = checkpoint.startVitals.mana;
            stamina = checkpoint.startVitals.stamina;
        }

        Vitals vitals = new Vitals(hp, stats.getMaxHp(), mana, stats.getMaxMana(),
                stamina, stats.getMaxSta());
        Equipment equipment = new Equipment();
        equipment.equipWeapon(campaign.getWeaponAttackBonus(), campaign.getWeaponAttackSpeedBonus());
        equipment.equipArmor(campaign.getArmorPhysicalBonus(), campaign.getArmorMagicBonus());
        Position position = new Position(spawn.x(), spawn.y());
        Bounds hitbox = new Bounds(PLAYER_HITBOX_SIZE, PLAYER_HITBOX_SIZE);
        Team team = Team.PLAYER;

        CombatEntity player = switch (characterId) {
            case "fighter" -> new Fighter(1L, position, hitbox, stats, vitals, equipment, team);
            case "mage" -> new Mage(1L, position, hitbox, stats, vitals, equipment, team);
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
        player.setSkillDamageMultiplier(io.github.pyralis.economy.MetaStats.skillMultiplier(characterId, campaign.getProfileSnapshot()));
        return player;
    }

    public static String displayName(String characterId) {
        return switch (normalize(characterId)) {
            case "fighter" -> "Đấu sĩ";
            case "mage" -> "Pháp sư";
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
    }

    public static String attackStyle(String characterId) {
        return switch (normalize(characterId)) {
            case "fighter" -> "Cận chiến · sát thương vật lý";
            case "mage" -> "Tầm xa · sát thương phép";
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
    }

    public static String skillName(String characterId) {
        return switch (normalize(characterId)) {
            case "fighter" -> "Trảm Tro";
            case "mage" -> "Mũi Lửa Khởi Nguyên";
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
    }

    public static String skillDescription(String characterId) {
        return switch (normalize(characterId)) {
            case "fighter" -> "Quạt 90° trong bán kính 2,2 tile; sát thương 1,8× power vật lý; hồi 5 HP mỗi địch trúng đòn. 14 mana · hồi 5 giây.";
            case "mage" -> "Đạn thẳng dừng ở kẻ địch đầu tiên hoặc tường; tầm 9 tile; sát thương 2× power phép. 30 mana · hồi 5 giây.";
            default -> throw new IllegalArgumentException("Unknown character class: " + characterId);
        };
    }

    private static String normalize(String characterId) {
        return Objects.requireNonNull(characterId, "characterId").toLowerCase(Locale.ROOT);
    }
}