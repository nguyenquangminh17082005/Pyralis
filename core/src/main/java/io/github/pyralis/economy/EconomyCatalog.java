package io.github.pyralis.economy;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.*;

/** The same authored JSON is used by runtime services and the asset preview tools. */
public final class EconomyCatalog {
    public record Item(String id, String name, String kind, int tier, int price, int attack,
                       int armor, int resist, int stock, String icon, String character) {
        public boolean weapon() { return kind.equals("sword") || kind.equals("staff"); }
        public boolean potion() { return kind.equals("consumable"); }
    }
    public enum Track { HP, POWER, MANA, SKILL_DAMAGE }
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final EnumMap<Track, int[]> prices = new EnumMap<>(Track.class);
    private final EnumMap<Track, Float> bonuses = new EnumMap<>(Track.class);
    private final int mobGold, mobSouls, bossGold, bossSouls, clearGold, potionHp, potionMana, potionLimit;

    public EconomyCatalog(String source) {
        JsonValue root = new JsonReader().parse(source);
        for (JsonValue row : root.get("items")) {
            Item item = new Item(row.getString("id"), row.getString("name"), row.getString("kind"),
                    row.getInt("tier"), row.getInt("price"), row.getInt("attackBonus"),
                    row.getInt("armorBonus"), row.getInt("magicResistBonus"), row.getInt("stockPerChapter"),
                    row.getString("icon"), row.getString("compatibleCharacter"));
            if (item.price() < 0 || item.stock() < 0 || items.putIfAbsent(item.id(), item) != null)
                throw new IllegalArgumentException("Invalid/duplicate item: " + item.id());
        }
        for (Track track : Track.values()) {
            JsonValue row = root.get("upgrades").get(track.name());
            int[] costs = row.get("prices").asIntArray();
            float bonus = row.getFloat("bonusPerRank");
            if (costs.length != 3 || Arrays.stream(costs).anyMatch(cost -> cost <= 0) || bonus <= 0)
                throw new IllegalArgumentException("Invalid upgrade: " + track);
            prices.put(track, costs); bonuses.put(track, bonus);
        }
        JsonValue loot = root.get("loot");
        mobGold = loot.getInt("mobGold"); mobSouls = loot.getInt("mobSouls");
        bossGold = loot.getInt("bossGold"); bossSouls = loot.getInt("bossSouls");
        clearGold = loot.getInt("normalClearGold");
        JsonValue potions = root.get("potions");
        potionHp = potions.getInt("restoreHp"); potionMana = potions.getInt("restoreMana");
        potionLimit = potions.getInt("carryLimitEach");
    }
    public Item item(String id) {
        Item item = items.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item: " + id);
        return item;
    }
    public List<Item> shopItems(String character) {
        requireClass(character);
        String weapon = character.equals("mage") ? "staff" : "sword";
        List<Item> result = new ArrayList<>();
        for (String kind : List.of(weapon, "armor")) {
            items.values().stream().filter(i -> i.kind().equals(kind) && i.tier() > 1).forEach(result::add);
            result.add(item(kind.equals("armor") ? "mana_potion" : "hp_potion"));
        }
        return List.copyOf(result);
    }
    public int price(Track track, int currentRank) { return prices.get(track)[currentRank]; }
    public float bonus(Track track) { return bonuses.get(track); }
    public int gold(boolean boss) { return boss ? bossGold : mobGold; }
    public int souls(boolean boss) { return boss ? bossSouls : mobSouls; }
    public int clearGold() { return clearGold; }
    public int potionRestore(boolean hp) { return hp ? potionHp : potionMana; }
    public int potionLimit() { return potionLimit; }
    public static void requireClass(String id) {
        if (!"fighter".equals(id) && !"mage".equals(id)) throw new IllegalArgumentException("Unknown class: " + id);
    }
}
