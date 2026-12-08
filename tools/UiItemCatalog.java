import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Proposed economy, shared by exported data and the UI preview. */
final class UiItemCatalog {
    record Item(String id,String name,String kind,int tier,int price,int power,int armor,int resist,int stock,String icon) {
        String tierName(){return tier==1?"Đồng":tier==2?"Bạc":tier==3?"Vàng":tier==4?"Kim cương":"";}
        String stats(){return kind.equals("sword")||kind.equals("staff")?"Sát thương +"+power:kind.equals("armor")?"Giáp +"+armor+" · Kháng phép +"+resist:id.equals("hp_potion")?"Hồi 40 HP":"Hồi 40 MP";}
    }
    static final List<Item> ITEMS=create();
    private static List<Item> create() {
        List<Item> items=new ArrayList<>();String[] types={"sword","staff","armor"},names={"Kiếm","Trượng","Giáp"},tiers={"bronze","silver","gold","diamond"},vn={"Đồng","Bạc","Vàng","Kim cương"};
        for(int type=0;type<3;type++)for(int tier=0;tier<4;tier++) {
            int price=type==2?new int[]{0,120,260,420}[tier]:new int[]{0,180,340,520}[tier];
            items.add(new Item(types[type]+"_"+tiers[tier],names[type]+" "+vn[tier],types[type],tier+1,price,type==2?0:new int[]{0,6,12,18}[tier],type==2?new int[]{3,7,12,18}[tier]:0,type==2?new int[]{2,4,7,10}[tier]:0,tier==0?0:1,"icon-"+types[type]+"-"+tiers[tier]));
        }
        items.add(new Item("hp_potion","Bình HP","consumable",0,35,0,0,0,4,"icon-hp-potion"));
        items.add(new Item("mana_potion","Bình MP","consumable",0,30,0,0,0,4,"icon-mp-potion"));return List.copyOf(items);
    }
    static Item get(String id){return ITEMS.stream().filter(i->i.id.equals(id)).findFirst().orElseThrow();}
    static void write()throws Exception {
        List<String> rows=new ArrayList<>();
        for(Item i:ITEMS)rows.add(String.format(Locale.ROOT,"""
            {"id":"%s","name":"%s","kind":"%s","tier":%d,"price":%d,"attackBonus":%d,"armorBonus":%d,"magicResistBonus":%d,"stockPerChapter":%d,"icon":"%s","compatibleCharacter":"%s"}
            """,i.id,i.name,i.kind,i.tier,i.price,i.power,i.armor,i.resist,i.stock,i.icon,i.kind.equals("sword")?"fighter":i.kind.equals("staff")?"mage":"any").strip());
        String json="""
            {
              "schemaVersion":2,"balanceStatus":"proposed-for-playtest","currency":"gold",
              "tierOrder":["bronze","silver","gold","diamond"],
              "startingEquipment":{"fighter":"sword_bronze","mage":"staff_bronze","armor":"armor_bronze"},
              "shopRule":{"clearedNormalRoomsRequired":2,"purchasableEquipmentTiers":[2,3,4],"resetStockOnNewChapter":true,"rejectSameOrLowerTier":true,"requiresPreviousTier":false},
              "loot":{"mobGold":8,"mobSouls":1,"bossGold":80,"bossSouls":10,"normalClearGold":10},
              "upgrades":{
                "HP":{"bonusPerRank":5,"prices":[10,20,30]},
                "POWER":{"bonusPerRank":1,"prices":[10,20,30]},
                "MANA":{"bonusPerRank":5,"prices":[10,20,30]},
                "SKILL_DAMAGE":{"bonusPerRank":0.1,"prices":[20,40,60]}
              },
              "potions":{"restoreHp":40,"restoreMana":40,"carryLimitEach":3},
              "items":[
            """+String.join(",\n",rows)+"\n]}\n";
        Path path=Path.of("assets/data/items.json");Files.createDirectories(path.getParent());Files.writeString(path,json,StandardCharsets.UTF_8);
    }
}
