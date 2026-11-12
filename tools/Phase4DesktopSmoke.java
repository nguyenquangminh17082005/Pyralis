import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.presentation.*;
import io.github.pyralis.progression.*;
import io.github.pyralis.model.EnemyRole;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.*;

/** Test-only pilot uses normal actions/ticks. UI transactions use actual pointer/key events. */
public final class Phase4DesktopSmoke extends ApplicationAdapter {
    private final PyralisGame game=new PyralisGame();
    private GameScreen current;private CampaignPilot pilot;
    private String mode="BOOT",kind="fighter",savedBefore;
    private int frame,delay,ticks,walking,classes,retries,records;
    private boolean deathProven,retryCheck,logged,rollbackDone,cancelDone,raceDone,storyBlock,storyRecovered,bankRecovered,finalRecovered;
    private int raceGold,raceHp,cancelGold;
    private String cancelWeapon;
    private Throwable failure;
    private final List<String> report=new ArrayList<>();
    private final Set<String> completedRooms=new HashSet<>();
    public static void main(String[] args){
        if(System.getProperty("pyralis.saveDir")==null)throw new IllegalStateException("Isolated profile required");
        var c=new Lwjgl3ApplicationConfiguration();c.setWindowedMode(1280,720);c.setInitialVisible(false);c.disableAudio(true);c.useVsync(false);c.setForegroundFPS(60);
        new Lwjgl3Application(new Phase4DesktopSmoke(),c);
    }
    @Override public void create(){game.create();report.add("class,room,outcome,hp,gold,pending,saved,weapon,hpPotions,attacks,skills,dashes");}
    @Override public void resize(int w,int h){game.resize(w,h);}
    private RoomPlaySession scene(){return current.session();}
    private Stage stage(){var p=Gdx.input.getInputProcessor();return p instanceof Stage s?s:(Stage)((InputMultiplexer)p).getProcessors().first();}
    private TextButton find(Group group,String key,boolean named){for(Actor a:group.getChildren()){if(a instanceof TextButton b&&(named?key.equals(b.getName()):key.equals(b.getText().toString())))return b;if(a instanceof Group g){var b=find(g,key,named);if(b!=null)return b;}}return null;}
    private TextButton button(String label){return find(stage().getRoot(),label,false);}
    private TextButton named(String name){return find(stage().getRoot(),name,true);}
    private void tap(String label){tap(button(label));}
    private void tapName(String name){tap(named(name));}
    private void tap(TextButton b){check(b!=null&&!b.isDisabled(),"Missing/enabled button in "+mode);var p=stage().stageToScreenCoordinates(b.localToStageCoordinates(new Vector2(b.getWidth()/2,b.getHeight()/2)));var input=Gdx.input.getInputProcessor();input.touchDown(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);input.touchUp(Math.round(p.x),Math.round(p.y),0,Input.Buttons.LEFT);}
    private void key(int code){var p=Gdx.input.getInputProcessor();p.keyDown(code);p.keyUp(code);}
    private void next(String next,int frames){mode=next;delay=frames;}
    private Path save(String file){return Path.of(System.getProperty("pyralis.saveDir"),file);}
    private void block()throws Exception{savedBefore=Files.readString(save("save.json"));Files.createDirectory(save("save.json.tmp"));}
    private void unblock()throws Exception{Files.delete(save("save.json.tmp"));}
    private boolean firstBoss(){return kind.equals("fighter")&&scene().definition().id().equals("c1_r4");}
    private int savedSouls(){return game.loadSaveData().profile.soulBalance;}
    private void record(){
        if(logged)return;logged=true;records++;var c=scene().campaign();String state=scene().room().getState().name();
        report.add(String.join(",",kind,scene().definition().id(),state,""+scene().player().getVitals().getHp(),""+c.getGold(),""+c.getSoulsEarnedInChapter(),""+savedSouls(),c.getWeaponId(),""+c.getHpPotions(),""+pilot.attacks,""+pilot.skills,""+pilot.dashes));
        if(scene().room().getState()!=RoomState.FAILED)completedRooms.add(kind+":"+scene().definition().id());
    }
    @Override public void render(){
        if(failure!=null)return;
        try{
            if(++frame>10000)throw new IllegalStateException("Native timeout "+mode);
            if(game.getScreen() instanceof GameScreen s){
                if(current!=s){
                    current=s;
                    if(retryCheck){
                        var cp=game.loadSaveData().checkpoint;
                        check(scene().definition().id().equals(cp.entryRoomId)&&scene().campaign().getGold()==cp.gold&&scene().campaign().getSoulsEarnedInChapter()==0,"Real Retry checkpoint/wallet");
                        check(scene().player().getVitals().getHp()==scene().player().getBaseStats().getMaxHp()&&scene().combat().skillRemaining()==0&&scene().combat().dashRemaining()==0,"Real Retry vitals/timers");
                        capture("actual-ai-retry");retryCheck=false;
                    }
                    var t=io.github.pyralis.world.RoomTemplates.byId(scene().definition().mapPath().replace("maps/","").replace(".tmx",""));
                    pilot=new CampaignPilot(new io.github.pyralis.world.CollisionNavigationAdapter(scene().geometry().collision(),t.width(),t.height()));logged=false;ticks=0;walking=0;next("PLAY",0);
                }
                if(delay==0&&mode.equals("PLAY")){
                    for(int i=0;i<40&&(scene().room().getState()==RoomState.LOADING||scene().room().getState()==RoomState.ACTIVE);i++){
                        if(firstBoss()&&!storyBlock&&!storyRecovered&&scene().enemies().getFirst().getHp()<60){block();storyBlock=true;}
                        if(rollbackDone&&!deathProven&&kind.equals("fighter")&&scene().definition().id().equals("c1_r1"))scene().tick(1f/60f,Vector2.Zero);
                        else pilot.step(scene(),1f/60f);
                        if(++ticks>180*60)throw new IllegalStateException("Pilot stuck "+kind+" "+scene().definition().id());
                    }
                }
                if(delay==0&&mode.equals("WALK")){
                    for(int i=0;i<40;i++){if(pilot.approachPortal(scene(),1f/60f)){key(Input.Keys.E);next("PORTAL",2);break;}if(++walking>120*60)throw new IllegalStateException("Portal path stuck");}
                }
                current.render(current.flow().blocksGameplay()?1f/60f:0);
            }else game.render();
            if(delay>0){delay--;return;}
            switch(mode){
                case "BOOT" -> {game.startNewCampaign(kind);next("WAIT",3);}
                case "PLAY" -> {
                    var state=scene().room().getState();
                    if(state==RoomState.FAILED){deathProven=true;retryCheck=true;record();capture(kind+"-actual-death");check(++retries<=2,"Pilot exhausted real retries");if(Files.isDirectory(save("save.json.tmp")))unblock();next("RETRY",28);}
                    else if(state==RoomState.PORTAL_READY||state==RoomState.STORY){record();capture(kind+"-"+scene().definition().id()+"-clear");next(state==RoomState.STORY?"STORY":"WALK",1);}
                }
                case "RETRY" -> {tap("Thử lại chương");next("WAIT",3);}
                case "STORY" -> {
                    if(stage().getRoot().findActor("story-save-gate")!=null){check(storyBlock&&scene().campaign().getSoulsEarnedInChapter()==30&&savedSouls()==0,"Story failure banked Soul");check(savedBefore.equals(Files.readString(save("save.json"))),"Story failure changed save");capture("story-save-failed");unblock();storyRecovered=true;tap("Thử lưu lại");next("STORY",3);break;}
                    check(current.storyReader()!=null,"Missing story reader");
                    if(kind.equals("mage")&&scene().definition().isFinalBossRoom()&&!finalRecovered){block();tap("Bỏ qua");next("FINAL_FAIL",3);break;}
                    capture(kind+"-"+scene().definition().id()+"-story");tap("Bỏ qua");next("POST_STORY",3);
                }
                case "FINAL_FAIL" -> {check(scene().room().getState()==RoomState.STORY&&scene().campaign().getSoulsEarnedInChapter()==30&&savedSouls()==150,"Final failure partially banked");check(savedBefore.equals(Files.readString(save("save.json"))),"Final failure changed save");capture("final-save-failed");unblock();finalRecovered=true;tap("Bỏ qua");next("POST_STORY",3);}
                case "POST_STORY" -> {
                    if(scene().room().getState()==RoomState.VICTORY){classes++;check(savedSouls()==classes*90&&!game.canContinue(),"Final bank/checkpoint");capture(kind+"-victory");tap("Về menu");next("AFTER_WIN",3);}else{check(scene().room().getState()==RoomState.PORTAL_READY,"Story portal missing");next("WALK",0);}
                }
                case "PORTAL" -> {
                    check(current.flow().overlay()==GameplayFlow.Overlay.PORTAL,"E did not open portal");
                    if(!scene().campaign().isShopUnlocked()){check(button("Shop · Sau phòng 2")!=null&&button("Shop · Sau phòng 2").isDisabled(),"R1 shop gate");tap("Đi tiếp");next("WAIT",3);}
                    else{tap("Cửa hàng");next("SHOP",3);}
                }
                case "SHOP" -> shop();
                case "CONFIRM" -> {tap("Đồng ý");next("SHOP",3);}
                case "ROLLBACK_CONFIRM" -> {tap("Đồng ý");next("ROLLBACK_EXIT",3);}
                case "ROLLBACK_EXIT" -> {check(scene().campaign().getArmorId().equals("armor_silver")&&scene().campaign().getGold()==4,"R2 purchase fixture");capture("r2-armor-before-rollback");key(Input.Keys.ESCAPE);key(Input.Keys.ESCAPE);key(Input.Keys.ESCAPE);next("ROLLBACK_PAUSE",2);}
                case "ROLLBACK_PAUSE" -> {tap("Về menu");next("ROLLBACK_MENU",3);}
                case "ROLLBACK_MENU" -> {check(game.loadSaveData().checkpoint.gold==0&&game.loadSaveData().checkpoint.armorId.equals("armor_bronze")&&savedSouls()==0,"Menu banked pending items/Soul");rollbackDone=true;tap(game.continueLabel());next("WAIT",3);}
                case "CANCEL_CONFIRM" -> {key(Input.Keys.ESCAPE);key(Input.Keys.ESCAPE);next("CANCEL_CHECK",3);}
                case "CANCEL_CHECK" -> {check(stage().getRoot().findActor("shop-view")==null&&current.flow().overlay()==GameplayFlow.Overlay.PORTAL,"Cancelled shop reopened");check(scene().campaign().getGold()==cancelGold&&scene().campaign().getWeaponId().equals(cancelWeapon),"Cancel purchased gear");cancelDone=true;capture("shop-cancel-closed");tap("Cửa hàng");next("SHOP",3);}
                case "RACE_CHECK" -> {check(stage().getRoot().findActor("shop-view")==null&&current.flow().overlay()==GameplayFlow.Overlay.PORTAL,"Queued refresh reopened shop");check(scene().campaign().getGold()==raceGold-35&&scene().campaign().getHpPotions()==raceHp+1,"Race duplicated/refunded transaction");raceDone=true;capture("shop-refresh-closed");tap("Cửa hàng");next("SHOP",3);}
                case "BANK_FAIL" -> {check(scene().campaign().getCurrentChapterId().equals("chapter_1")&&scene().campaign().getSoulsEarnedInChapter()==30&&savedSouls()==0,"Cross-chapter failure partially committed");check(savedBefore.equals(Files.readString(save("save.json"))),"Cross-chapter save changed");capture("chapter-save-failed");tap("Đóng");unblock();bankRecovered=true;next("SHOP",2);}
                case "AFTER_WIN" -> {
                    if(classes==1){kind="mage";game.startNewCampaign(kind);next("WAIT",3);}else{savedBefore=Files.readString(save("save.json"));tap("Nhật ký");next("JOURNAL",3);}
                }
                case "JOURNAL" -> {tapName("journal-memory_03");next("REPLAY",3);}
                case "REPLAY" -> {check(savedBefore.equals(Files.readString(save("save.json")))&&savedSouls()==180,"Journal changed reward/profile");capture("earned-journal-replay");tap("Đóng");tap("Quay lại menu");next("UPGRADE_MENU",3);}
                case "UPGRADE_MENU" -> {tap("Chỉ số & Kỹ năng");next("UPGRADE",3);}
                case "UPGRADE" -> {tapName("upgrade-HP");next("UPGRADE_CHECK",3);}
                case "UPGRADE_CHECK" -> {var profile=game.loadSaveData().profile;check(profile.soulBalance==170&&profile.upgrades.get("fighter").hp==1&&profile.upgrades.get("mage").hp==0,"Earned Soul upgrade");capture("earned-soul-upgrade");check(completedRooms.size()==24&&deathProven&&rollbackDone&&cancelDone&&raceDone&&storyRecovered&&bankRecovered&&finalRecovered,"Missing scenario");Files.writeString(Path.of(System.getProperty("pyralis.smokeOutput"),"native-playthrough.csv"),String.join("\n",report)+"\n");System.out.println("PHASE4_NATIVE_PASS:24 distinct rooms, both default classes, actual AI/combat/no stat boosts, UI source shops/story/final bank, rollback Continue, closed-shop callbacks, IO failures/retry, read-only journal and upgrade with earned Souls. Records="+records+" actual retries="+retries);Gdx.app.exit();}
                default -> {}
            }
        }catch(Throwable e){failure=e;try{Files.writeString(Path.of(System.getProperty("pyralis.smokeOutput"),"native-failed.csv"),String.join("\n",report));}catch(Exception ignored){}e.printStackTrace();Gdx.app.exit();}
    }
    private void shop()throws Exception{
        var c=scene().campaign();check(stage().getRoot().findActor("shop-view")!=null,"Shop not visible");
        for(var item:io.github.pyralis.economy.EconomyData.catalog().shopItems(kind))check(named("buy-"+item.id())!=null,"Missing class shop item");
        check(named("buy-"+(kind.equals("mage")?"sword_silver":"staff_silver"))==null,"Wrong class weapon displayed");
        if(kind.equals("fighter")&&scene().definition().id().equals("c1_r2")&&!rollbackDone){tapName("buy-armor_silver");next("ROLLBACK_CONFIRM",2);return;}
        String item=CampaignPilot.nextPurchase(c,id->named("buy-"+id)!=null&&!named("buy-"+id).isDisabled());
        if(item!=null){
            if(item.startsWith("sword")&&!cancelDone){cancelGold=c.getGold();cancelWeapon=c.getWeaponId();tapName("buy-"+item);next("CANCEL_CONFIRM",2);return;}
            if(firstBoss()&&!raceDone&&item.equals("hp_potion")){raceGold=c.getGold();raceHp=c.getHpPotions();tapName("buy-hp_potion");tap("Về cổng");next("RACE_CHECK",3);return;}
            capture(kind+"-"+scene().definition().id()+"-shop");tapName("buy-"+item);next(item.contains("potion")?"SHOP":"CONFIRM",3);return;
        }
        if(firstBoss()&&!bankRecovered){block();tap("Đi tiếp");next("BANK_FAIL",3);return;}
        tap("Đi tiếp");next("WAIT",3);
    }
    private static void capture(String name){var pixels=Pixmap.createFromFrameBuffer(0,0,Gdx.graphics.getBackBufferWidth(),Gdx.graphics.getBackBufferHeight());try{PixmapIO.writePNG(Gdx.files.absolute(Path.of(System.getProperty("pyralis.smokeOutput"),name+".png").toString()),pixels,6,true);}finally{pixels.dispose();}}
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    @Override public void dispose(){game.dispose();if(failure!=null)throw new IllegalStateException("Phase4 native failed at "+mode,failure);}
}
