import java.util.List;

/** Asset events and suggested mix settings; the gameplay event owner triggers playback. */
final class SfxCatalog {
    record Cue(String id,String name,String category,double seconds,double volume,int minIntervalMs,int maxVoices){}
    static final List<Cue> CUES=List.of(
        new Cue("sword-swing","Chém thường","combat",.24,.48,90,3),
        new Cue("ash-cleave","Trảm Tro","combat",.56,.65,150,2),
        new Cue("mage-bolt","Đạn phép thường","combat",.30,.46,100,3),
        new Cue("primordial-flame","Mũi Lửa Khởi Nguyên","combat",.66,.65,150,2),
        new Cue("hit","Trúng đòn","combat",.16,.35,65,3),
        new Cue("player-hurt","Người chơi bị thương","combat",.34,.64,180,1),
        new Cue("enemy-death","Quái chết","combat",.45,.45,100,2),
        new Cue("boss-death","Boss chết","combat",1.48,.70,1000,1),
        new Cue("dash","Lướt","combat",.22,.42,120,2),
        new Cue("potion-hp","Uống bình HP","item",.49,.55,300,1),
        new Cue("potion-mp","Uống bình MP","item",.57,.55,300,1),
        new Cue("shop-buy","Mua thành công","ui",.60,.55,200,1),
        new Cue("ui-hover","Rê nút","ui",.055,.22,90,1),
        new Cue("ui-click","Chọn nút","ui",.11,.36,80,1),
        new Cue("ui-denied","Thao tác bị từ chối","ui",.25,.42,180,1),
        new Cue("portal-open","Cổng mở","progress",1.12,.62,700,1),
        new Cue("defeat","Thua","progress",1.40,.62,1000,1),
        new Cue("victory","Thắng","progress",1.60,.65,1000,1),
        new Cue("enemy-shot","Cung thủ bắn","combat",.23,.36,100,3),
        new Cue("boss-warning","Boss báo đòn","combat",.48,.58,300,1),
        new Cue("spike-activate","Gai bật","combat",.20,.48,150,1)
    );
    static RetroSynth synth(Cue c) {
        RetroSynth s=new RetroSynth(c.seconds);
        switch(c.id) {
            case "spike-activate"->{s.noise(0,.07,.5,5,7000,20261204);s.tone(0,.12,180,70,.35,6,"triangle");s.bell(.005,1600,.18,.22);s.bell(.012,2400,.14,.12);}
            case "sword-swing"->{s.noise(0,.20,.9,3,4800,11);s.tone(.02,.16,600,120,.20,3,"triangle");}
            case "ash-cleave"->{s.noise(0,.45,1.0,3,2400,12);s.tone(.015,.30,210,48,.75,4,"triangle");s.noise(.13,.38,.25,5,5500,13);}
            case "mage-bolt"->{s.tone(0,.26,1100,360,.65,4,"sine");s.tone(.012,.20,1700,700,.20,5,"triangle");}
            case "primordial-flame"->{s.tone(0,.18,300,1500,.45,1,"triangle");s.tone(.10,.48,850,140,.65,3,"sine");s.noise(.10,.52,.35,4,3600,17);}
            case "hit"->{s.noise(0,.11,.7,6,2600,19);s.tone(0,.14,210,65,.65,6,"triangle");}
            case "player-hurt"->{s.tone(0,.27,300,90,.6,3,"square");s.noise(.01,.20,.3,5,1600,23);}
            case "enemy-death"->{s.tone(0,.35,360,45,.5,4,"triangle");s.noise(.025,.36,.65,5,1100,29);}
            case "boss-death"->{s.noise(0,1.3,1.0,4,550,31);s.tone(0,.9,120,32,.9,4,"sine");s.tone(.15,.9,360,65,.3,5,"triangle");s.noise(.15,1.1,.25,5,3400,37);}
            case "dash"->{s.noise(0,.19,.65,3,4500,41);s.tone(0,.16,180,550,.17,3,"sine");}
            case "potion-hp"->{s.tone(0,.12,190,380,.4,2,"sine");s.tone(.08,.15,250,500,.3,3,"sine");s.notes(.14,.10,.23,.3,64,67,72);}
            case "potion-mp"->{s.tone(0,.13,320,660,.3,2,"sine");s.notes(.10,.10,.26,.4,76,79,83);s.tone(.08,.42,800,1200,.15,5,"sine");}
            case "shop-buy"->{s.notes(0,.09,.32,.5,79,83,86);s.noise(.015,.06,.12,6,5800,43);}
            case "ui-hover"->s.tone(0,.055,720,840,.4,4,"sine");
            case "ui-click"->{s.tone(0,.10,520,700,.4,5,"triangle");s.tone(.012,.06,1100,900,.1,4,"sine");}
            case "ui-denied"->{s.tone(0,.09,180,140,.4,2,"square");s.tone(.115,.12,150,100,.4,3,"square");}
            case "portal-open"->{s.notes(.02,.14,.5,.4,60,67,72,76,79);s.tone(0,.9,95,210,.18,2,"sine");s.noise(.01,.9,.13,3,2200,47);}
            case "defeat"->s.notes(0,.23,.58,.45,64,60,57,52);
            case "victory"->{s.notes(0,.13,.50,.40,60,64,67,72,76,79);s.bell(.85,523.25,.70,.35);s.bell(.85,659.25,.70,.25);s.bell(.85,783.99,.70,.25);}
            case "enemy-shot"->{s.noise(0,.08,.7,7,3800,53);s.tone(.01,.18,780,150,.4,5,"triangle");}
            case "boss-warning"->{s.tone(0,.44,120,195,.55,1.5,"sine");s.bell(.01,390,.42,.25);}
            default->throw new IllegalArgumentException(c.id);
        }
        return s;
    }
}
