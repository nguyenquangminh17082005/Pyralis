import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;

/** Checks the exported Skin with libGDX's real loader, plus representative purchases. */
final class UiKitCheck {
    static void verify(Skin skin) {
        require(skin.getAtlas().getRegions().size==36,"Expected 36 atlas regions");
        int icons=0;
        for(var region:skin.getAtlas().getRegions())if(region.name.startsWith("icon-")) {
            require(region.getRegionWidth()==32&&region.getRegionHeight()==32,"Icon must be 32x32");icons++;
        }
        require(icons==21,"Expected 21 icons");
        for(String id:new String[]{"button-up","button-over","button-down","button-disabled","bar-back","panel","slot-diamond"})
            require(skin.getDrawable(id) instanceof NinePatchDrawable,"Missing NinePatch: "+id);
        for(String font:new String[]{"default-font","small-font"})for(char c:UiFontBuilder.VIETNAMESE.toCharArray())
            require(skin.getFont(font).getData().hasGlyph(c),"Missing Vietnamese glyph: "+c);
        require(UiItemCatalog.ITEMS.size()==14,"Expected 12 equipment and 2 potions");
        for(String kind:new String[]{"sword","staff","armor"}) {
            int price=-1,power=-1,armor=-1,resist=-1;
            for(var item:UiItemCatalog.ITEMS)if(item.kind().equals(kind)) {
                require(item.price()>price,"Prices must increase");require(item.power()>=power&&item.armor()>=armor&&item.resist()>=resist,"Stats must not decrease");
                require(item.stock()==(item.tier()==1?0:1),"Bronze must not be stocked");
                price=item.price();power=item.power();armor=item.armor();resist=item.resist();skin.getDrawable(item.icon());
            }
        }
        PyralisUiDemo d=new PyralisUiDemo(false);
        require(UiShopView.reason(d,UiItemCatalog.get("sword_bronze"))!=null,"Cannot buy bronze");
        require(UiShopView.reason(d,UiItemCatalog.get("staff_silver"))!=null,"Cannot buy wrong class");
        UiShopView.apply(d,UiItemCatalog.get("sword_silver"));
        require(d.gold==10&&d.weaponTier==2&&d.stock.get("sword_silver")==0,"Purchase should debit once and equip");
        require(UiShopView.reason(d,UiItemCatalog.get("sword_silver"))!=null,"Cannot buy same tier");
        d.gold=600;UiShopView.apply(d,UiItemCatalog.get("sword_diamond"));
        require(d.gold==80&&d.weaponTier==4,"Direct upgrade to diamond");
        require(UiShopView.reason(d,UiItemCatalog.get("sword_gold"))!=null,"Cannot downgrade");
        d.hpPotions=3;require(UiShopView.reason(d,UiItemCatalog.get("hp_potion"))!=null,"Potion cap");
        System.out.println("UI checks passed: Skin, 36 regions, 21 icons, Vietnamese fonts, four tiers and shop transactions");
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
