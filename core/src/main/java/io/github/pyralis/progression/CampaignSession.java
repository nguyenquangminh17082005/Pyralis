package io.github.pyralis.progression;

import io.github.pyralis.economy.EconomyCatalog.Item;
import io.github.pyralis.economy.EconomyData;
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

    private ProfileDto profile;
    private int soulsEarnedInChapter;
    private final Set<String> rewardIds = new LinkedHashSet<>();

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
        this.soulsEarnedInChapter = 0;
        this.rewardIds.clear();

        this.weaponId = Objects.requireNonNull(defaultWeaponId);
        this.weaponAttackBonus = 0;
        this.weaponAttackSpeedBonus = 0f;

        this.armorId = "armor_bronze";
        Item bronzeArmor = EconomyData.catalog().item(this.armorId);
        this.armorPhysicalBonus = bronzeArmor.armor();
        this.armorMagicBonus = bronzeArmor.resist();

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
        for (Item item : EconomyData.catalog().shopItems(charId)) {
            shopStock.put(item.id(), item.stock());
        }
    }

    public boolean isShopUnlocked() {
        return clearedNormalRoomIds.size() >= ROOMS_REQUIRED_FOR_SHOP;
    }

    public boolean recordClearedNormalRoom(String roomId) {
        return clearedNormalRoomIds.add(Objects.requireNonNull(roomId));
    }

    public int grantRoomClearRewards(RoomDefinition roomDef) {
        int clearGold = roomDef.clearReward() == null ? 0 : roomDef.clearReward().gold();
        String key = "clear:" + currentChapterId + ":" + roomDef.id();
        return creditReward(key, clearGold, 0) ? clearGold : 0;
    }

    public boolean creditReward(String rewardId, int goldDelta, int soulsDelta) {
        if (goldDelta < 0 || soulsDelta < 0 || rewardId == null) {
            throw new IllegalArgumentException("Invalid reward");
        }
        if (rewardIds.contains(rewardId)) {
            return false;
        }
        int nextGold = Math.addExact(this.gold, goldDelta);
        int nextSouls = Math.addExact(this.soulsEarnedInChapter, soulsDelta);
        rewardIds.add(rewardId);
        this.gold = nextGold;
        this.soulsEarnedInChapter = nextSouls;
        return true;
    }

    public void replaceProfile(ProfileDto nextProfile) {
        this.profile = nextProfile.deepCopy();
    }

    public int getSoulsEarnedInChapter() {
        return soulsEarnedInChapter;
    }

    public void bankPendingSouls() {
        if (soulsEarnedInChapter > 0) {
            profile.soulBalance = Math.addExact(profile.soulBalance, soulsEarnedInChapter);
            soulsEarnedInChapter = 0;
        }
    }

    public CampaignSession fork() {
        CampaignSession copy = new CampaignSession(this.profile);
        copy.soulsEarnedInChapter = this.soulsEarnedInChapter;
        copy.rewardIds.addAll(this.rewardIds);
        copy.campaignId = this.campaignId;
        copy.characterId = this.characterId;
        copy.currentChapterId = this.currentChapterId;
        copy.currentRoomId = this.currentRoomId;
        copy.gold = this.gold;
        copy.weaponId = this.weaponId;
        copy.weaponAttackBonus = this.weaponAttackBonus;
        copy.weaponAttackSpeedBonus = this.weaponAttackSpeedBonus;
        copy.armorId = this.armorId;
        copy.armorPhysicalBonus = this.armorPhysicalBonus;
        copy.armorMagicBonus = this.armorMagicBonus;
        copy.hpPotions = this.hpPotions;
        copy.manaPotions = this.manaPotions;
        copy.startVitals = this.startVitals != null ? this.startVitals.deepCopy() : null;
        copy.clearedNormalRoomIds.addAll(this.clearedNormalRoomIds);
        copy.shopStock.putAll(this.shopStock);
        copy.chapterCheckpoint = this.chapterCheckpoint != null ? this.chapterCheckpoint.deepCopy() : null;
        return copy;
    }

    public void adopt(CampaignSession other) {
        Objects.requireNonNull(other);
        this.profile = other.profile.deepCopy();
        this.soulsEarnedInChapter = other.soulsEarnedInChapter;
        this.rewardIds.clear();
        this.rewardIds.addAll(other.rewardIds);
        this.campaignId = other.campaignId;
        this.characterId = other.characterId;
        this.currentChapterId = other.currentChapterId;
        this.currentRoomId = other.currentRoomId;
        this.gold = other.gold;
        this.weaponId = other.weaponId;
        this.weaponAttackBonus = other.weaponAttackBonus;
        this.weaponAttackSpeedBonus = other.weaponAttackSpeedBonus;
        this.armorId = other.armorId;
        this.armorPhysicalBonus = other.armorPhysicalBonus;
        this.armorMagicBonus = other.armorMagicBonus;
        this.hpPotions = other.hpPotions;
        this.manaPotions = other.manaPotions;
        this.startVitals = other.startVitals != null ? other.startVitals.deepCopy() : null;
        this.clearedNormalRoomIds.clear();
        this.clearedNormalRoomIds.addAll(other.clearedNormalRoomIds);
        this.shopStock.clear();
        this.shopStock.putAll(other.shopStock);
        this.chapterCheckpoint = other.chapterCheckpoint != null ? other.chapterCheckpoint.deepCopy() : null;
    }

    public CheckpointDto advanceToDestination(TransitionContext context, VitalsDto fullRefillVitals) {
        Objects.requireNonNull(context, "TransitionContext cannot be null");
        if (!Objects.equals(campaignId, context.campaignId())
            || !Objects.equals(currentRoomId, context.sourceRoomId())
            || !Objects.equals(currentChapterId, context.sourceChapterId())) {
            throw new IllegalStateException("Stale transition");
        }

        RoomDefinition source = RoomCatalog.room(currentRoomId);
        if (!Objects.equals(source.nextRoomId(), context.nextRoomId())
            || (context.isCrossChapter()
                ? !Objects.equals(source.nextChapterId(), context.destinationChapterId())
                : !currentChapterId.equals(context.destinationChapterId()))) {
            throw new IllegalStateException("Invalid destination");
        }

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
        this.soulsEarnedInChapter = 0;
        this.rewardIds.clear();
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

    // --- D4.1 & D4.2: Theo doi ky uc da xem theo tung class ---

    public boolean hasSeenStoryForCurrentClass(String storyId) {
        return characterId != null && profile.hasSeenStory(characterId, storyId);
    }

    public boolean markStorySeenForCurrentClass(String storyId) {
        Objects.requireNonNull(characterId, "characterId cannot be null");
        return profile.markStorySeen(characterId, storyId);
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
}
