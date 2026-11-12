package io.github.pyralis.persistence;

import io.github.pyralis.economy.EconomyCatalog;
import io.github.pyralis.economy.EconomyData;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.RoomCatalog;
import java.util.LinkedHashMap;
import java.util.Set;

/** Strict validation; unknown IDs/versions never silently become a new game. */
final class SaveValidation {
    private SaveValidation() {}
    static void migrate(SaveFileDto dto) {
        if (dto.schemaVersion != 1) return;
        // Schema 1 had no Soul/ranks. Keep all known story, equipment and resources.
        dto.profile.soulBalance = 0;
        dto.profile.upgrades = new ProfileDto().upgrades;
        if (dto.checkpoint != null) {
            var cp = dto.checkpoint;
            // Schema 1 D used null for no armor. Map that known state to the agreed Bronze starter.
            if (cp.armorId == null || "none".equals(cp.armorId)) cp.armorId = "armor_bronze";
            if (cp.shopStock == null) cp.shopStock = new LinkedHashMap<>();
            for (String id : cp.shopStock.keySet()) EconomyData.catalog().item(id);
            var stock = new LinkedHashMap<String, Integer>();
            for (var item : EconomyData.catalog().shopItems(cp.characterId))
                stock.put(item.id(), cp.shopStock.getOrDefault(item.id(), item.stock()));
            cp.shopStock = stock;
            normalizeGear(cp);
        }
        dto.schemaVersion = SaveDtos.CURRENT_SCHEMA_VERSION;
    }
    static void validate(SaveFileDto dto) {
        require(dto != null && dto.schemaVersion == SaveDtos.CURRENT_SCHEMA_VERSION, "Unsupported save version");
        ProfileDto profile = dto.profile;
        require(profile != null && profile.soulBalance >= 0 && profile.upgrades != null, "Invalid profile wallet");
        require(profile.unlockedStoryIds != null && Set.of("memory_01", "memory_02", "memory_03").containsAll(profile.unlockedStoryIds), "Unknown story ID");
        require(profile.upgrades.keySet().equals(Set.of("fighter", "mage")), "Invalid upgrade classes");
        for (var ranks : profile.upgrades.values()) {
            require(ranks != null, "Missing ranks");
            for (var track : EconomyCatalog.Track.values()) require(ranks.rank(track) >= 0 && ranks.rank(track) <= 3, "Invalid rank");
        }
        if (dto.checkpoint == null) return;
        var cp = dto.checkpoint;
        EconomyCatalog.requireClass(cp.characterId);
        require(cp.campaignId != null && !cp.campaignId.isBlank(), "Missing campaign ID");
        var room = RoomCatalog.room(cp.entryRoomId);
        require(room.chapterId().equals(cp.chapterId) && cp.entryRoomId.endsWith("_r1"), "Invalid chapter checkpoint");
        require(cp.gold >= 0 && cp.hpPotions >= 0 && cp.hpPotions <= 3 && cp.manaPotions >= 0 && cp.manaPotions <= 3, "Invalid resources");
        require(cp.clearedNormalRoomIds != null && cp.clearedNormalRoomIds.isEmpty(), "Checkpoint must be chapter entry");
        require(cp.startVitals != null && cp.startVitals.hp > 0 && cp.startVitals.mana >= 0 && cp.startVitals.stamina >= 0, "Invalid vitals");
        var max = io.github.pyralis.economy.MetaStats.fullVitals(cp.characterId, profile);
        require(cp.startVitals.hp <= max.hp && cp.startVitals.mana <= max.mana && cp.startVitals.stamina <= max.stamina, "Vitals exceed maximum");
        validateGear(cp);
        require(cp.shopStock != null && cp.shopStock.size() == 8, "Invalid stock");
        for (var item : EconomyData.catalog().shopItems(cp.characterId)) {
            Integer stock = cp.shopStock.get(item.id());
            require(stock != null && stock >= 0 && stock <= item.stock(), "Invalid stock: " + item.id());
        }
    }
    private static void normalizeGear(CheckpointDto cp) {
        var weapon = EconomyData.catalog().item(cp.weaponId); var armor = EconomyData.catalog().item(cp.armorId);
        cp.weaponAttackBonus = weapon.attack(); cp.weaponAttackSpeedBonus = 0;
        cp.armorPhysicalBonus = armor.armor(); cp.armorMagicBonus = armor.resist();
    }
    private static void validateGear(CheckpointDto cp) {
        var weapon = EconomyData.catalog().item(cp.weaponId); var armor = EconomyData.catalog().item(cp.armorId);
        require(weapon.weapon() && weapon.character().equals(cp.characterId) && armor.kind().equals("armor"), "Incompatible equipment");
        require(cp.weaponAttackBonus == weapon.attack() && cp.weaponAttackSpeedBonus == 0
                && cp.armorPhysicalBonus == armor.armor() && cp.armorMagicBonus == armor.resist(), "Invalid equipment modifiers");
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
