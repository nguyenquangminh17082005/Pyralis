import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;

/** Actual Scene2D HUD and component layouts using the exported Skin. */
final class UiDemoViews {
    static void hud(PyralisUiDemo d) {
        Table resources=panel(d,16,565,342,139);resources.pad(10);resources.add(new Label(d.mage?"Pháp sư":"Đấu sĩ",d.skin,"gold")).colspan(2).left().padBottom(4).row();
        meter(d,resources,"hp",d.hp,d.mage?85:120);meter(d,resources,"mp",d.mp,d.mage?100:40);meter(d,resources,"stamina",d.stamina,d.mage?80:100);
        Label chapter=new Label(d.boss?"Chương 1 · Phòng Boss":"Chương 1 · Phòng 3",d.skin);chapter.setAlignment(Align.center);place(d,chapter,435,671,500,32);
        if(d.boss) {
            ProgressBar bar=new ProgressBar(0,450,1,false,d.skin,"boss");bar.setValue(236);
            Stack stack=new Stack(bar,center(d,"Vệ Binh Cổng Tro   236 / 450",false));place(d,stack,432,623,604,32);
        } else place(d,center(d,"7 địch còn lại",true),535,637,300,26);
        Table gold=panel(d,1080,648,182,56);gold.add(new Image(d.skin.getDrawable("icon-gold"))).size(32);gold.add(new Label(Integer.toString(d.gold),d.skin,"gold")).padLeft(8);
        TextButton pause=new TextButton("II",d.skin);place(d,pause,1202,586,60,46);pause.addListener(new ChangeListener(){public void changed(ChangeEvent e,Actor a){new Dialog("Tạm dừng",d.skin).text("Tiếp tục khi bạn đã sẵn sàng.").button("Tiếp tục").show(d.stage);}});
        Table belt=panel(d,16,16,1248,120);belt.pad(10);belt.defaults().padRight(16);
        belt.add(tile(d,"icon-hp-potion","1 · ×"+d.hpPotions,"Bình HP",false)).width(115);
        belt.add(tile(d,"icon-mp-potion","2 · ×"+d.mpPotions,"Bình MP",false)).width(115);
        belt.add(tile(d,d.mage?"icon-skill-primordial-flame":"icon-skill-ash-cleave","Q · Sẵn sàng",d.mage?"Mũi Lửa":"Trảm Tro",false)).width(190);
        belt.add(tile(d,"icon-dash","SPACE","Lướt",false)).width(150);
        belt.add().expandX();
        belt.add(tile(d,UiItemCatalog.get(d.weaponId()).icon(),UiItemCatalog.get(d.weaponId()).tierName(),"Vũ khí",true)).width(165);
        belt.add(tile(d,UiItemCatalog.get(d.armorId()).icon(),UiItemCatalog.get(d.armorId()).tierName(),"Giáp",true)).width(165);
        place(d,center(d,"WASD: di chuyển · Click: đánh · Q: ngắm chiêu · SPACE: lướt",true),270,140,740,28);
    }
    private static void meter(PyralisUiDemo d,Table parent,String type,float value,int max) {
        ProgressBar bar=new ProgressBar(0,max,1,false,d.skin,type);bar.setValue(value);Label text=center(d,(int)value+" / "+max,true);text.setColor(d.skin.getColor("text"));
        parent.add(new Image(d.skin.getDrawable("icon-"+type))).size(24).padRight(8);parent.add(new Stack(bar,text)).width(270).height(24).padBottom(3).row();
    }
    private static Table tile(PyralisUiDemo d,String icon,String key,String caption,boolean gear) {
        Table table=new Table();Table slot=new Table();String tier=gear&&icon!=null?icon.substring(icon.lastIndexOf('-')+1):null;slot.setBackground(d.skin.getDrawable(tier==null?"slot":"slot-"+tier));if(icon!=null)slot.add(new Image(d.skin.getDrawable(icon))).size(48);
        table.add(slot).size(60).padRight(9);Table text=new Table();text.add(new Label(caption,d.skin,"small")).left().row();Label value=new Label(key,d.skin,"small");value.setColor(d.skin.getColor("text"));text.add(value).left();table.add(text).left();return table;
    }
    static void icons(PyralisUiDemo d) {
        Table back=panel(d,16,16,1248,688);back.setColor(1,1,1,1);
        place(d,new Label("Đồng / Bạc / Vàng / Kim cương",d.skin,"gold"),36,652,650,38);
        place(d,new Label("Tài nguyên và kỹ năng",d.skin,"gold"),760,652,480,38);
        String[] ids={"sword-bronze","sword-silver","sword-gold","sword-diamond","staff-bronze","staff-silver","staff-gold","staff-diamond","armor-bronze","armor-silver","armor-gold","armor-diamond"};
        String[] utility={"hp-potion","mp-potion","gold","skill-ash-cleave","skill-primordial-flame","dash","hp","mp","stamina"};
        String[] names={"Bình HP","Bình MP","Vàng","Trảm Tro","Mũi Lửa","Lướt","HP","MP","Stamina"};
        for(int i=0;i<12;i++) {
            String tier=new String[]{"Đồng","Bạc","Vàng","Kim cương"}[i%4],type=new String[]{"Kiếm","Trượng","Giáp"}[i/4];
            iconCell(d,"icon-"+ids[i],type+" "+tier,36+i%4*176,460-i/4*155,"slot-"+new String[]{"bronze","silver","gold","diamond"}[i%4]);
        }
        for(int i=0;i<9;i++)iconCell(d,"icon-"+utility[i],names[i],760+i%3*160,460-i/3*155,"slot");
        String[] states={"button-up","button-over","button-down","button-disabled"},labels={"Thường","Rê chuột","Nhấn","Khóa"};
        for(int i=0;i<4;i++){Stack s=new Stack(new Image(d.skin.getDrawable(states[i])),center(d,labels[i],true));place(d,s,36+i*147,44,135,42);}
        place(d,new Label("21 icon 32×32 · Font tiếng Việt",d.skin,"small"),760,46,470,38);
    }
    private static void iconCell(PyralisUiDemo d,String icon,String text,int x,int y,String background) {
        Table card=new Table();card.setBackground(d.skin.getDrawable(background));card.add(new Image(d.skin.getDrawable(icon))).size(76).padTop(8).row();card.add(new Label(text,d.skin,"small")).padBottom(8);place(d,card,x,y,158,138);
    }
    static Table panel(PyralisUiDemo d,int x,int y,int w,int h){Table table=new Table();table.setBackground(d.skin.getDrawable("panel"));place(d,table,x,y,w,h);return table;}
    static Label center(PyralisUiDemo d,String text,boolean small){Label l=new Label(text,d.skin,small?"small":"default");l.setAlignment(Align.center);return l;}
    static void place(PyralisUiDemo d,Actor actor,int x,int y,int width,int height){actor.setBounds(x,y,width,height);d.stage.addActor(actor);}
}
