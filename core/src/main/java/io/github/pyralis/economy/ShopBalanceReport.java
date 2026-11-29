package io.github.pyralis.economy;

import io.github.pyralis.economy.EconomyCatalog.Item;
import io.github.pyralis.progression.RoomCatalog;

import java.util.ArrayList;
import java.util.List;

/**
 * D3.1: Doi chieu gia va chi so 4 bac trang bi so voi bac Dong theo thu nhap hien tai
 * (giu nguyen 8 mon hop class, auto-equip, cap binh; khong tu sua gia/thuong).
 */
public final class ShopBalanceReport {
    private ShopBalanceReport() {}

    public record GearBenefitRow(
        String itemId,
        String name,
        String kind,
        int tier,
        int price,
        int deltaAttackVsBronze,
        int deltaArmorVsBronze,
        int deltaResistVsBronze,
        String earliestAffordableMilestone
    ) {}

    public static List<GearBenefitRow> buildGearBenefitTable(String characterId) {
        EconomyCatalog.requireClass(characterId);
        EconomyCatalog catalog = EconomyData.catalog();
        Item bronzeWeapon = catalog.item("mage".equals(characterId) ? "staff_bronze" : "sword_bronze");
        Item bronzeArmor = catalog.item("armor_bronze");

        int goldAfterC1R2 = cumulativeGoldAt(1, 2, false);
        int goldAfterC1R3 = cumulativeGoldAt(1, 3, false);
        int goldAfterC1Boss = cumulativeGoldAt(1, 3, true);
        int goldAfterC2R2 = goldAfterC1Boss + cumulativeGoldAt(2, 2, false);
        int goldAfterC2Boss = goldAfterC1Boss + cumulativeGoldAt(2, 3, true);

        List<GearBenefitRow> rows = new ArrayList<>();
        for (Item item : catalog.shopItems(characterId)) {
            if (item.potion()) continue;
            int dAtk = item.weapon() ? (item.attack() - bronzeWeapon.attack()) : 0;
            int dArmor = "armor".equals(item.kind()) ? (item.armor() - bronzeArmor.armor()) : 0;
            int dRes = "armor".equals(item.kind()) ? (item.resist() - bronzeArmor.resist()) : 0;
            String milestone = resolveMilestone(
                item.price(), goldAfterC1R2, goldAfterC1R3, goldAfterC1Boss, goldAfterC2R2, goldAfterC2Boss
            );
            rows.add(new GearBenefitRow(
                item.id(), item.name(), item.kind(), item.tier(), item.price(), dAtk, dArmor, dRes, milestone
            ));
        }
        return List.copyOf(rows);
    }

    public static int cumulativeGoldAt(int chapter, int normalRoomsCleared, boolean bossCleared) {
        EconomyCatalog catalog = EconomyData.catalog();
        int mobs = 0;
        for (int r = 1; r <= normalRoomsCleared; r++) {
            mobs += RoomCatalog.room("c" + chapter + "_r" + r).enemies().size();
        }
        int gold = mobs * catalog.gold(false) + normalRoomsCleared * catalog.clearGold();
        if (bossCleared) {
            gold += catalog.gold(true);
        }
        return gold;
    }

    private static String resolveMilestone(int price, int c1r2, int c1r3, int c1b, int c2r2, int c2b) {
        if (price <= c1r2) return "C1_R2";
        if (price <= c1r3) return "C1_R3";
        if (price <= c1b) return "C1_BOSS";
        if (price <= c2r2) return "C2_R2";
        if (price <= c2b) return "C2_BOSS";
        return "C3";
    }
}
