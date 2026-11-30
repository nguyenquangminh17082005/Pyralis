package io.github.pyralis.persistence;

import io.github.pyralis.economy.EconomyCatalog.Track;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class SaveDtos {
    public static final int CURRENT_SCHEMA_VERSION = 3;

    private SaveDtos() {}

    public static class SaveFileDto {
        public int schemaVersion = CURRENT_SCHEMA_VERSION;
        public ProfileDto profile = new ProfileDto();
        public CheckpointDto checkpoint;

        public SaveFileDto() {}

        public SaveFileDto(ProfileDto profile, CheckpointDto checkpoint) {
            this.schemaVersion = CURRENT_SCHEMA_VERSION;
            this.profile = profile != null ? profile.deepCopy() : new ProfileDto();
            this.checkpoint = checkpoint != null ? checkpoint.deepCopy() : null;
        }
    }

    public static class RanksDto {
        public int hp;
        public int power;
        public int mana;
        public int skillDamage;

        public RanksDto() {}

        public int rank(Track track) {
            return switch (Objects.requireNonNull(track)) {
                case HP -> hp;
                case POWER -> power;
                case MANA -> mana;
                case SKILL_DAMAGE -> skillDamage;
            };
        }

        public void increment(Track track) {
            switch (Objects.requireNonNull(track)) {
                case HP -> hp++;
                case POWER -> power++;
                case MANA -> mana++;
                case SKILL_DAMAGE -> skillDamage++;
            }
        }

        public RanksDto deepCopy() {
            RanksDto copy = new RanksDto();
            copy.hp = this.hp;
            copy.power = this.power;
            copy.mana = this.mana;
            copy.skillDamage = this.skillDamage;
            return copy;
        }
    }

    /**
     * D4.1: Tap ky uc da xem rieng cho tung class (fighter/mage).
     * Tach biet voi unlockedStoryIds (Nhat ky chung).
     */
    public static class SeenStoriesDto {
        public Set<String> fighter = new LinkedHashSet<>();
        public Set<String> mage = new LinkedHashSet<>();

        public SeenStoriesDto() {}

        public Set<String> forClass(String characterId) {
            if ("fighter".equals(characterId)) {
                if (fighter == null) fighter = new LinkedHashSet<>();
                return fighter;
            }
            if ("mage".equals(characterId)) {
                if (mage == null) mage = new LinkedHashSet<>();
                return mage;
            }
            throw new IllegalArgumentException("Unknown character class: " + characterId);
        }

        public boolean hasSeen(String characterId, String storyId) {
            return storyId != null && forClass(characterId).contains(storyId);
        }

        public boolean markSeen(String characterId, String storyId) {
            return forClass(characterId).add(Objects.requireNonNull(storyId, "storyId cannot be null"));
        }

        public void mergeFrom(SeenStoriesDto other) {
            if (other == null) return;
            if (other.fighter != null) forClass("fighter").addAll(other.fighter);
            if (other.mage != null) forClass("mage").addAll(other.mage);
        }

        public SeenStoriesDto deepCopy() {
            SeenStoriesDto copy = new SeenStoriesDto();
            if (this.fighter != null) copy.fighter.addAll(this.fighter);
            if (this.mage != null) copy.mage.addAll(this.mage);
            return copy;
        }
    }

    public static class ProfileDto {
        public int soulBalance = 0;
        public Map<String, RanksDto> upgrades = new LinkedHashMap<>();
        public Set<String> unlockedStoryIds = new LinkedHashSet<>();
        public SeenStoriesDto seenStoriesByClass = new SeenStoriesDto();
        public boolean completedGame = false;

        public ProfileDto() {
            upgrades.put("fighter", new RanksDto());
            upgrades.put("mage", new RanksDto());
        }

        public boolean hasSeenStory(String characterId, String storyId) {
            if (seenStoriesByClass == null) {
                seenStoriesByClass = new SeenStoriesDto();
            }
            return seenStoriesByClass.hasSeen(characterId, storyId);
        }

        public boolean markStorySeen(String characterId, String storyId) {
            if (seenStoriesByClass == null) {
                seenStoriesByClass = new SeenStoriesDto();
            }
            return seenStoriesByClass.markSeen(characterId, storyId);
        }

        public Set<String> seenStoriesFor(String characterId) {
            if (seenStoriesByClass == null) {
                seenStoriesByClass = new SeenStoriesDto();
            }
            return Collections.unmodifiableSet(seenStoriesByClass.forClass(characterId));
        }

        public void mergeSeenStoriesFrom(ProfileDto other) {
            if (other == null || other.seenStoriesByClass == null) return;
            if (seenStoriesByClass == null) {
                seenStoriesByClass = new SeenStoriesDto();
            }
            seenStoriesByClass.mergeFrom(other.seenStoriesByClass);
        }

        public ProfileDto deepCopy() {
            ProfileDto copy = new ProfileDto();
            copy.soulBalance = this.soulBalance;
            copy.upgrades.clear();
            if (this.upgrades != null) {
                this.upgrades.forEach((k, v) -> copy.upgrades.put(k, v != null ? v.deepCopy() : new RanksDto()));
            }
            copy.upgrades.putIfAbsent("fighter", new RanksDto());
            copy.upgrades.putIfAbsent("mage", new RanksDto());
            if (this.unlockedStoryIds != null) {
                copy.unlockedStoryIds.addAll(this.unlockedStoryIds);
            }
            copy.seenStoriesByClass = this.seenStoriesByClass != null
                ? this.seenStoriesByClass.deepCopy()
                : new SeenStoriesDto();
            copy.completedGame = this.completedGame;
            return copy;
        }
    }

    public static class VitalsDto {
        public int hp;
        public int mana;
        public int stamina;

        public VitalsDto() {}

        public VitalsDto(int hp, int mana, int stamina) {
            this.hp = hp;
            this.mana = mana;
            this.stamina = stamina;
        }

        public VitalsDto deepCopy() {
            return new VitalsDto(hp, mana, stamina);
        }
    }

    public static class CheckpointDto {
        public String campaignId;
        public String characterId;
        public String chapterId;
        public String entryRoomId;
        public int gold;
        public String weaponId;
        public int weaponAttackBonus;
        public float weaponAttackSpeedBonus;
        public String armorId;
        public int armorPhysicalBonus;
        public int armorMagicBonus;
        public int hpPotions;
        public int manaPotions;
        public VitalsDto startVitals = new VitalsDto(120, 40, 100);
        public Set<String> clearedNormalRoomIds = new LinkedHashSet<>();
        public Map<String, Integer> shopStock = new LinkedHashMap<>();

        public CheckpointDto() {}

        public CheckpointDto(
            String campaignId,
            String characterId,
            String chapterId,
            String entryRoomId,
            int gold,
            String weaponId,
            int weaponAttackBonus,
            float weaponAttackSpeedBonus,
            String armorId,
            int armorPhysicalBonus,
            int armorMagicBonus,
            int hpPotions,
            int manaPotions,
            VitalsDto startVitals,
            Set<String> clearedNormalRoomIds,
            Map<String, Integer> shopStock
        ) {
            this.campaignId = campaignId;
            this.characterId = characterId;
            this.chapterId = chapterId;
            this.entryRoomId = entryRoomId;
            this.gold = gold;
            this.weaponId = weaponId;
            this.weaponAttackBonus = weaponAttackBonus;
            this.weaponAttackSpeedBonus = weaponAttackSpeedBonus;
            this.armorId = armorId;
            this.armorPhysicalBonus = armorPhysicalBonus;
            this.armorMagicBonus = armorMagicBonus;
            this.hpPotions = hpPotions;
            this.manaPotions = manaPotions;
            this.startVitals = startVitals != null ? startVitals.deepCopy() : new VitalsDto(120, 40, 100);
            if (clearedNormalRoomIds != null) {
                this.clearedNormalRoomIds.addAll(clearedNormalRoomIds);
            }
            if (shopStock != null) {
                this.shopStock.putAll(shopStock);
            }
        }

        public CheckpointDto deepCopy() {
            return new CheckpointDto(
                campaignId,
                characterId,
                chapterId,
                entryRoomId,
                gold,
                weaponId,
                weaponAttackBonus,
                weaponAttackSpeedBonus,
                armorId,
                armorPhysicalBonus,
                armorMagicBonus,
                hpPotions,
                manaPotions,
                startVitals != null ? startVitals.deepCopy() : null,
                new LinkedHashSet<>(clearedNormalRoomIds),
                new LinkedHashMap<>(shopStock)
            );
        }
    }
}
