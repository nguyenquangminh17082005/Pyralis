package io.github.pyralis.persistence;

import io.github.pyralis.economy.EconomyCatalog;
import io.github.pyralis.economy.EconomyCatalog.Item;
import io.github.pyralis.economy.EconomyCatalog.Track;
import io.github.pyralis.economy.EconomyData;
import io.github.pyralis.economy.MetaStats;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.RanksDto;
import io.github.pyralis.persistence.SaveDtos.SaveFileDto;
import io.github.pyralis.persistence.SaveDtos.SeenStoriesDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomDefinition;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class SaveValidation {
    private static final Set<String> VALID_STORIES = Set.of("memory_01", "memory_02", "memory_03");
    private static final Set<String> VALID_CLASSES = Set.of("fighter", "mage");

    private SaveValidation() {}

    /**
     * D4.1: Migration tu save cu (schema 1 / schema 2) len schema 3:
     * - Schema 1: giu dung quy tac migration goc (soulBalance=0, upgrades moi, chuan hoa gear/shopStock).
     * - Schema 2 -> 3: giu nguyen soulBalance, upgrades, unlockedStoryIds (Nhat ky chung), checkpoint;
     *   khoi tao seenStoriesByClass rong cho ca hai class fighter & mage.
     */
    static void migrate(SaveFileDto dto) {
        if (dto == null) return;
        if (dto.profile == null) {
            dto.profile = new ProfileDto();
        }
        if (dto.profile.unlockedStoryIds == null) {
            dto.profile.unlockedStoryIds = new LinkedHashSet<>();
        }
        if (dto.schemaVersion == 1) {
            dto.profile.soulBalance = 0;
            dto.profile.upgrades = new ProfileDto().upgrades;
            dto.profile.seenStoriesByClass = new SeenStoriesDto();
            if (dto.checkpoint != null) {
                CheckpointDto cp = dto.checkpoint;
                if (cp.armorId == null || "none".equals(cp.armorId)) {
                    cp.armorId = "armor_bronze";
                }
                if (cp.shopStock == null) {
                    cp.shopStock = new LinkedHashMap<>();
                }
                EconomyCatalog catalog = EconomyData.catalog();
                for (String key : cp.shopStock.keySet()) {
                    catalog.item(key);
                }
                Map<String, Integer> migratedStock = new LinkedHashMap<>();
                for (Item item : catalog.shopItems(cp.characterId)) {
                    migratedStock.put(item.id(), cp.shopStock.getOrDefault(item.id(), item.stock()));
                }
                cp.shopStock = migratedStock;
                normalizeGear(cp);
            }
            dto.schemaVersion = SaveDtos.CURRENT_SCHEMA_VERSION;
        } else if (dto.schemaVersion == 2) {
            dto.profile.seenStoriesByClass = new SeenStoriesDto();
            dto.schemaVersion = SaveDtos.CURRENT_SCHEMA_VERSION;
        } else if (dto.schemaVersion == SaveDtos.CURRENT_SCHEMA_VERSION) {
            if (dto.profile.seenStoriesByClass == null) {
                dto.profile.seenStoriesByClass = new SeenStoriesDto();
            }
            if (dto.profile.seenStoriesByClass.fighter == null) {
                dto.profile.seenStoriesByClass.fighter = new LinkedHashSet<>();
            }
            if (dto.profile.seenStoriesByClass.mage == null) {
                dto.profile.seenStoriesByClass.mage = new LinkedHashSet<>();
            }
        }
    }

    static void validate(SaveFileDto dto) {
        require(dto != null && dto.schemaVersion == SaveDtos.CURRENT_SCHEMA_VERSION, "Unsupported save version");
        require(dto.profile != null && dto.profile.soulBalance >= 0 && dto.profile.upgrades != null,
            "Invalid profile wallet");
        require(dto.profile.unlockedStoryIds != null && VALID_STORIES.containsAll(dto.profile.unlockedStoryIds),
            "Unknown story ID");

        require(dto.profile.upgrades.keySet().equals(VALID_CLASSES), "Invalid upgrade classes");
        for (RanksDto ranks : dto.profile.upgrades.values()) {
            require(ranks != null, "Missing ranks");
            for (Track track : Track.values()) {
                int r = ranks.rank(track);
                require(r >= 0 && r <= 3, "Invalid rank");
            }
        }

        require(dto.profile.seenStoriesByClass != null, "Missing seen stories by class");
        validateSeenSet(dto.profile.seenStoriesByClass.fighter, dto.profile.unlockedStoryIds);
        validateSeenSet(dto.profile.seenStoriesByClass.mage, dto.profile.unlockedStoryIds);

        if (dto.checkpoint == null) {
            return;
        }

        CheckpointDto cp = dto.checkpoint;
        EconomyCatalog.requireClass(cp.characterId);
        require(cp.campaignId != null && !cp.campaignId.isBlank(), "Missing campaign ID");

        RoomDefinition entryRoom = RoomCatalog.room(cp.entryRoomId);
        require(entryRoom.chapterId().equals(cp.chapterId) && cp.entryRoomId.endsWith("_r1"),
            "Invalid chapter checkpoint");
        require(cp.gold >= 0 && cp.hpPotions >= 0 && cp.hpPotions <= 3
            && cp.manaPotions >= 0 && cp.manaPotions <= 3, "Invalid resources");
        require(cp.clearedNormalRoomIds != null && cp.clearedNormalRoomIds.isEmpty(),
            "Checkpoint must be chapter entry");

        require(cp.startVitals != null && cp.startVitals.hp > 0
            && cp.startVitals.mana >= 0 && cp.startVitals.stamina >= 0, "Invalid vitals");
        VitalsDto maxVitals = MetaStats.fullVitals(cp.characterId, dto.profile);
        require(cp.startVitals.hp <= maxVitals.hp
            && cp.startVitals.mana <= maxVitals.mana
            && cp.startVitals.stamina <= maxVitals.stamina, "Vitals exceed maximum");

        validateGear(cp);

        require(cp.shopStock != null && cp.shopStock.size() == 8, "Invalid stock");
        for (Item item : EconomyData.catalog().shopItems(cp.characterId)) {
            Integer val = cp.shopStock.get(item.id());
            require(val != null && val >= 0 && val <= item.stock(), "Invalid stock: " + item.id());
        }
    }

    private static void validateSeenSet(Set<String> seen, Set<String> unlocked) {
        require(seen != null, "Missing seen stories set");
        for (String id : seen) {
            require(VALID_STORIES.contains(id), "Unknown story ID");
            require(unlocked.contains(id), "Seen story must be unlocked");
        }
    }

    private static void normalizeGear(CheckpointDto cp) {
        Item weapon = EconomyData.catalog().item(cp.weaponId);
        Item armor = EconomyData.catalog().item(cp.armorId);
        cp.weaponAttackBonus = weapon.attack();
        cp.weaponAttackSpeedBonus = 0f;
        cp.armorPhysicalBonus = armor.armor();
        cp.armorMagicBonus = armor.resist();
    }

    private static void validateGear(CheckpointDto cp) {
        Item weapon = EconomyData.catalog().item(cp.weaponId);
        Item armor = EconomyData.catalog().item(cp.armorId);

        require(weapon.weapon() && weapon.character().equals(cp.characterId) && "armor".equals(armor.kind()),
            "Incompatible equipment");
        require(cp.weaponAttackBonus == weapon.attack()
            && cp.weaponAttackSpeedBonus == 0f
            && cp.armorPhysicalBonus == armor.armor()
            && cp.armorMagicBonus == armor.resist(),
            "Invalid equipment modifiers");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
