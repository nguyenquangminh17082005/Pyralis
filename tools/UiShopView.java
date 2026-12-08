import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

/** Stateful shop design preview, independent of the team's production ShopService. */
final class UiShopView {
    static void show(PyralisUiDemo d) {
        UiDemoViews.panel(d,16,16,1248,688);UiDemoViews.place(d,new Label("CỬA HÀNG",d.skin,"title"),36,646,550,40);
        UiDemoViews.place(d,new Label((d.mage?"Pháp sư":"Đấu sĩ")+" · Chương 1 · Trang bị theo bậc",d.skin,"small"),36,614,800,28);
        Table money=new Table();money.add(new Image(d.skin.getDrawable("icon-gold"))).size(32);money.add(new Label(Integer.toString(d.gold),d.skin,"gold")).padLeft(8);UiDemoViews.place(d,money,1034,636,184,52);
        int n=0;for(var item:UiItemCatalog.ITEMS) {
            if(item.kind().equals(d.mage?"sword":"staff")||item.tier()==1)continue;
            card(d,item,36+n%4*240,354-n/4*250);n++;
        }
        Table detail=UiDemoViews.panel(d,1004,106,234,488);detail.pad(12);detail.add(new Label("Đang trang bị",d.skin,"gold")).left().row();
        detail.add(new Image(d.skin.getDrawable(UiItemCatalog.get(d.weaponId()).icon()))).size(64).padTop(14).row();
        detail.add(new Label(UiItemCatalog.get(d.weaponId()).name(),d.skin,"small")).padBottom(12).row();
        if(d.armorId()!=null){detail.add(new Image(d.skin.getDrawable(UiItemCatalog.get(d.armorId()).icon()))).size(64).row();detail.add(new Label(UiItemCatalog.get(d.armorId()).name(),d.skin,"small")).padBottom(12).row();}
        else detail.add(new Label("Chưa có giáp",d.skin,"small")).pad(12).row();
        Label info=new Label("Món mới thay trang bị cũ.\nBình HP và MP mang tối đa 3 bình mỗi loại.",d.skin,"small");info.setWrap(true);detail.add(info).width(206).expandY().top().row();
        detail.add(new Label("HP ×"+d.hpPotions+"  ·  MP ×"+d.mpPotions,d.skin,"small")).padBottom(12).row();
        TextButton next=new TextButton("Tiếp tục",d.skin);detail.add(next).width(206).height(44);next.addListener(new ChangeListener(){public void changed(ChangeEvent e,Actor a){d.view="hud";d.show();}});
        UiDemoViews.place(d,new Label("Tồn kho giữ trong chương · Mua xong mới trừ vàng và đổi trang bị",d.skin,"small"),36,42,920,32);
    }
    private static void card(PyralisUiDemo d,UiItemCatalog.Item item,int x,int y) {
        String tier=item.tier()==0?"slot":"slot-"+new String[]{"","bronze","silver","gold","diamond"}[item.tier()];
        Table card=new Table();card.setBackground(d.skin.getDrawable(tier));card.pad(9);card.add(new Label(item.name(),d.skin,"small")).padBottom(2).row();
        card.add(new Image(d.skin.getDrawable(item.icon()))).size(64).pad(2).row();
        Label stats=new Label(item.stats(),d.skin,"small");stats.setWrap(true);card.add(stats).width(198).height(38).row();
        Table price=new Table();price.add(new Image(d.skin.getDrawable("icon-gold"))).size(20);price.add(new Label(Integer.toString(item.price()),d.skin,"gold")).padLeft(4);price.add(new Label("  Còn "+d.stock.get(item.id()),d.skin,"small"));card.add(price).height(28).row();
        String reason=reason(d,item);TextButton buy=new TextButton(reason==null?"Mua":reason,d.skin,"small");buy.setDisabled(reason!=null);card.add(buy).width(198).height(34).padTop(4);
        buy.addListener(new ChangeListener(){public void changed(ChangeEvent event,Actor actor){confirm(d,item);}});UiDemoViews.place(d,card,x,y,224,232);
    }
    static String reason(PyralisUiDemo d,UiItemCatalog.Item i) {
        if(i.tier()==1)return "Trang bị khởi đầu";
        if(i.kind().equals(d.mage?"sword":"staff"))return "Sai nhân vật";
        if(!i.kind().equals("consumable")) {
            int equipped=i.kind().equals("armor")?d.armorTier:d.weaponTier;
            if(equipped==i.tier())return "Đang dùng";if(equipped>i.tier())return "Đã có món tốt hơn";
        }
        if(d.stock.get(i.id())<=0)return "Hết hàng";
        if(i.id().equals("hp_potion")&&d.hpPotions>=3||i.id().equals("mana_potion")&&d.mpPotions>=3)return "Đầy bình";
        if(d.gold<i.price())return "Thiếu vàng";return null;
    }
    private static void confirm(PyralisUiDemo d,UiItemCatalog.Item item) {
        String old=item.kind().equals("armor")?(d.armorId()==null?"Chưa có giáp":UiItemCatalog.get(d.armorId()).name()):UiItemCatalog.get(d.weaponId()).name();
        String text=item.name()+"\n"+item.stats()+"\nGiá: "+item.price()+" vàng"+(item.kind().equals("consumable")?"":"\nThay: "+old);
        Dialog dialog=new Dialog("Xác nhận mua",d.skin){protected void result(Object value){if(Boolean.TRUE.equals(value)&&reason(d,item)==null){apply(d,item);Gdx.app.postRunnable(d::show);}}};
        dialog.text(text);dialog.button("Đồng ý",true);dialog.button("Hủy",false);dialog.getContentTable().pad(24);dialog.getButtonTable().pad(12);dialog.show(d.stage);
    }
    static void apply(PyralisUiDemo d,UiItemCatalog.Item item) {
        if(reason(d,item)!=null)throw new IllegalStateException("Purchase not available");d.gold-=item.price();d.stock.compute(item.id(),(id,count)->count-1);
        if(item.kind().equals("armor"))d.armorTier=item.tier();else if(item.kind().equals("sword")||item.kind().equals("staff"))d.weaponTier=item.tier();else if(item.id().equals("hp_potion"))d.hpPotions++;else d.mpPotions++;
    }
}
