package io.github.pyralis.progression;

import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class CampaignSession {
    public static final int MAX_POTIONS_PER_TYPE = 3;
    public static final int ROOMS_REQUIRED_FOR_SHOP = 2;

    private final ProfileDto profile;

    private String campaignId;
    private String characterId;
    private String currentChapterId;
    private String currentRoomId;

    private int gold;
    private String weaponId;
    private int weaponAttackBonus;
    private float weaponAttackSpeedBonus;

    private String armorId;
    private int armorPhysicalBonus;
    private int armorMagicBonus;

    private int hpPotions;
    private int manaPotions;
    private VitalsDto startVitals;

    private final Set<String> clearedNormalRoomIds = new LinkedHashSet<>();
    private final Map<String, Integer> shopStock = new LinkedHashMap<>();

    private CheckpointDto chapterCheckpoint;

    public CampaignSession(ProfileDto profile) {
        this.profile = (profile != null) ? profile.deepCopy() : new ProfileDto();
    }

    public CheckpointDto startNewCampaign(
        String characterId,
        String firstChapterId,
        String firstRoomId,
        String defaultWeaponId,
        VitalsDto initialMaxVitals
    ) {
        this.campaignId = UUID.randomUUID().toString();
        this.characterId = Objects.requireNonNull(characterId);
        this.currentChapterId = Objects.requireNonNull(firstChapterId);
        this.currentRoomId = Objects.requireNonNull(firstRoomId);

        this.gold = 0;
        this.weaponId = Objects.requireNonNull(defaultWeaponId);
        this.weaponAttackBonus = 0;
        this.weaponAttackSpeedBonus = 0f;

        this.armorId = "armor_bronze";
        this.armorPhysicalBonus = 3;
        this.armorMagicBonus = 2;

        this.hpPotions = 2;
        this.manaPotions = 2;
        this.startVitals = Objects.requireNonNull(initialMaxVitals).deepCopy();

        this.clearedNormalRoomIds.clear();
        initDefaultChapterShopStock(characterId);

        this.chapterCheckpoint = captureCheckpointSnapshot();
        return this.chapterCheckpoint.deepCopy();
    }

    public void initDefaultChapterShopStock(String charId) {
        shopStock.clear();
        boolean isMage = "mage".equalsIgnoreCase(charId);
        shopStock.put(isMage ? "staff_silver" : "sword_silver", 1);
        shopStock.put(isMage ? "staff_gold" : "sword_gold", 1);
        shopStock.put(isMage ? "staff_diamond" : "sword_diamond", 1);
        shopStock.put("armor_silver", 1);
        shopStock.put("armor_gold", 1);
        shopStock.put("armor_diamond", 1);
        shopStock.put("hp_potion", 4);
        shopStock.put("mana_potion", 4);
    }

    public boolean isShopUnlocked() {
        return clearedNormalRoomIds.size() >= ROOMS_REQUIRED_FOR_SHOP;
    }

    public boolean recordClearedNormalRoom(String roomId) {
        return clearedNormalRoomIds.add(Objects.requireNonNull(roomId));
    }

    public RewardGrantReport grantRoomClearRewards(
        RoomDefinition roomDef,
        int accumulatedEnemyGold
    ) {
        RoomDefinition.ClearReward reward = roomDef.clearReward();
        int totalGoldAdded = accumulatedEnemyGold + (reward != null ? reward.gold() : 0);
        this.gold += totalGoldAdded;

        boolean hpPotionOverflow = false;
        boolean manaPotionOverflow = false;
        boolean weaponReplaced = false;
        boolean weaponSkipped = false;
        boolean armorReplaced = false;
        boolean armorSkipped = false;

        if (reward != null) {
            if (reward.hpPotions() > 0) {
                if (this.hpPotions + reward.hpPotions() > MAX_POTIONS_PER_TYPE) {
                    hpPotionOverflow = true;
                }
                this.hpPotions = Math.min(MAX_POTIONS_PER_TYPE, this.hpPotions + reward.hpPotions());
            }
            if (reward.manaPotions() > 0) {
                if (this.manaPotions + reward.manaPotions() > MAX_POTIONS_PER_TYPE) {
                    manaPotionOverflow = true;
                }
                this.manaPotions = Math.min(MAX_POTIONS_PER_TYPE, this.manaPotions + reward.manaPotions());
            }

            if (reward.rewardWeaponId() != null) {
                if (shouldAutoEquipWeapon(reward.weaponAttackBonus(), 0f)) {
                    this.weaponId = reward.rewardWeaponId();
                    this.weaponAttackBonus = reward.weaponAttackBonus();
                    this.weaponAttackSpeedBonus = 0f;
                    weaponReplaced = true;
                } else {
                    weaponSkipped = true;
                }
            }

            if (reward.rewardArmorId() != null) {
                if (shouldAutoEquipArmor(reward.armorPhysicalBonus(), reward.armorMagicBonus())) {
                    this.armorId = reward.rewardArmorId();
                    this.armorPhysicalBonus = reward.armorPhysicalBonus();
                    this.armorMagicBonus = reward.armorMagicBonus();
                    armorReplaced = true;
                } else {
                    armorSkipped = true;
                }
            }
        }

        return new RewardGrantReport(
            totalGoldAdded,
            hpPotionOverflow,
            manaPotionOverflow,
            weaponReplaced,
            weaponSkipped,
            armorReplaced,
            armorSkipped
        );
    }

    private boolean shouldAutoEquipWeapon(int newAtkBonus, float newAspdBonus) {
        if (this.weaponId == null) return true;
        boolean noneLower = newAtkBonus >= this.weaponAttackBonus && newAspdBonus >= this.weaponAttackSpeedBonus;
        boolean atLeastOneHigher = newAtkBonus > this.weaponAttackBonus || newAspdBonus > this.weaponAttackSpeedBonus;
        return noneLower && atLeastOneHigher;
    }

    private boolean shouldAutoEquipArmor(int newArmor, int newMagicResist) {
        if (this.armorId == null) return true;
        boolean noneLower = newArmor >= this.armorPhysicalBonus && newMagicResist >= this.armorMagicBonus;
        boolean atLeastOneHigher = newArmor > this.armorPhysicalBonus || newMagicResist > this.armorMagicBonus;
        return noneLower && atLeastOneHigher;
    }

    public CheckpointDto advanceToDestination(TransitionContext context, VitalsDto fullRefillVitals) {
        Objects.requireNonNull(context, "TransitionContext cannot be null");
        this.currentRoomId = Objects.requireNonNull(context.nextRoomId());

        if (context.isCrossChapter()) {
            this.currentChapterId = context.destinationChapterId();
            this.clearedNormalRoomIds.clear();
            initDefaultChapterShopStock(this.characterId);
            if (fullRefillVitals != null) {
                this.startVitals = fullRefillVitals.deepCopy();
            }
            this.chapterCheckpoint = captureCheckpointSnapshot();
        }
        return this.chapterCheckpoint.deepCopy();
    }

    public CheckpointDto retryChapter() {
        if (this.chapterCheckpoint == null) {
            throw new IllegalStateException("No chapter checkpoint available to restore.");
        }
        restoreFromCheckpoint(this.chapterCheckpoint);
        return this.chapterCheckpoint.deepCopy();
    }

    public void restoreFromCheckpoint(CheckpointDto snapshot) {
        CheckpointDto copy = Objects.requireNonNull(snapshot).deepCopy();
        this.campaignId = copy.campaignId;
        this.characterId = copy.characterId;
        this.currentChapterId = copy.chapterId;
        this.currentRoomId = copy.entryRoomId;
        this.gold = copy.gold;

        this.weaponId = copy.weaponId;
        this.weaponAttackBonus = copy.weaponAttackBonus;
        this.weaponAttackSpeedBonus = copy.weaponAttackSpeedBonus;

        this.armorId = copy.armorId;
        this.armorPhysicalBonus = copy.armorPhysicalBonus;
        this.armorMagicBonus = copy.armorMagicBonus;

        this.hpPotions = copy.hpPotions;
        this.manaPotions = copy.manaPotions;
        this.startVitals = copy.startVitals.deepCopy();

        this.clearedNormalRoomIds.clear();
        this.clearedNormalRoomIds.addAll(copy.clearedNormalRoomIds);

        this.shopStock.clear();
        this.shopStock.putAll(copy.shopStock);

        this.chapterCheckpoint = copy.deepCopy();
    }

    public CheckpointDto captureCheckpointSnapshot() {
        return new CheckpointDto(
            campaignId,
            characterId,
            currentChapterId,
            currentRoomId,
            gold,
            weaponId,
            weaponAttackBonus,
            weaponAttackSpeedBonus,
            armorId,
            armorPhysicalBonus,
            armorMagicBonus,
            hpPotions,
            manaPotions,
            startVitals != null ? startVitals.deepCopy() : new VitalsDto(120, 40, 100),
            new LinkedHashSet<>(clearedNormalRoomIds),
            new LinkedHashMap<>(shopStock)
        );
    }

    public boolean unlockStory(String storyId) {
        return profile.unlockedStoryIds.add(Objects.requireNonNull(storyId));
    }

    public void markCampaignVictory() {
        profile.completedGame = true;
        this.chapterCheckpoint = null;
    }

    public void deductGoldAndStock(String itemId, int price) {
        int stock = shopStock.getOrDefault(itemId, 0);
        if (stock <= 0 || gold < price) {
            throw new IllegalStateException("Invalid shop transaction state.");
        }
        gold -= price;
        shopStock.put(itemId, stock - 1);
    }

    public void equipPurchasedWeapon(String newWeaponId, int atkBonus, float aspdBonus) {
        this.weaponId = Objects.requireNonNull(newWeaponId);
        this.weaponAttackBonus = atkBonus;
        this.weaponAttackSpeedBonus = aspdBonus;
    }

    public void equipPurchasedArmor(String newArmorId, int physBonus, int magicBonus) {
        this.armorId = Objects.requireNonNull(newArmorId);
        this.armorPhysicalBonus = physBonus;
        this.armorMagicBonus = magicBonus;
    }

    public void addPurchasedPotion(boolean isHpPotion) {
        if (isHpPotion) {
            if (hpPotions >= MAX_POTIONS_PER_TYPE) throw new IllegalStateException("HP potions full");
            hpPotions++;
        } else {
            if (manaPotions >= MAX_POTIONS_PER_TYPE) throw new IllegalStateException("Mana potions full");
            manaPotions++;
        }
    }

    public boolean tryConsumePotion(boolean isHpPotion) {
        if (isHpPotion) {
            if (hpPotions <= 0) return false;
            hpPotions--;
            return true;
        } else {
            if (manaPotions <= 0) return false;
            manaPotions--;
            return true;
        }
    }

    public ProfileDto getProfileSnapshot() { return profile.deepCopy(); }
    public CheckpointDto getCheckpointSnapshot() {
        return chapterCheckpoint != null ? chapterCheckpoint.deepCopy() : null;
    }
    public String getCampaignId() { return campaignId; }
    public String getCharacterId() { return characterId; }
    public String getCurrentChapterId() { return currentChapterId; }
    public String getCurrentRoomId() { return currentRoomId; }
    public int getGold() { return gold; }
    public String getWeaponId() { return weaponId; }
    public int getWeaponAttackBonus() { return weaponAttackBonus; }
    public float getWeaponAttackSpeedBonus() { return weaponAttackSpeedBonus; }
    public String getArmorId() { return armorId; }
    public int getArmorPhysicalBonus() { return armorPhysicalBonus; }
    public int getArmorMagicBonus() { return armorMagicBonus; }
    public int getHpPotions() { return hpPotions; }
    public int getManaPotions() { return manaPotions; }
    public Set<String> getClearedNormalRoomIds() {
        return Collections.unmodifiableSet(clearedNormalRoomIds);
    }
    public Map<String, Integer> getShopStock() {
        return Collections.unmodifiableMap(shopStock);
    }

    public record RewardGrantReport(
        int goldAdded,
        boolean hpPotionOverflow,
        boolean manaPotionOverflow,
        boolean weaponReplaced,
        boolean weaponSkipped,
        boolean armorReplaced,
        boolean armorSkipped
    ) {}
}
