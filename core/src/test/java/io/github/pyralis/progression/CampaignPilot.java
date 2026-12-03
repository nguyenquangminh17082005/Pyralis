package io.github.pyralis.progression;

import com.badlogic.gdx.math.*;
import io.github.pyralis.combat.*;
import io.github.pyralis.economy.PotionService;
import io.github.pyralis.model.*;
import io.github.pyralis.world.*;
import java.util.*;

/** Test-only player. Uses normal movement/actions/vitals; never changes HP, stats, mobs or rewards. */
public final class CampaignPilot {
    private final Map<Long,Vector2> previousShots=new HashMap<>();
    private final Map<Long,Vector2> velocities=new HashMap<>();
    private final List<Vector2> directions=new ArrayList<>();
    private final NavigationMap navigation;
    private float elapsed,routeAt;
    private List<Vector2> route=List.of();private int waypoint;
    public int attacks,skills,dashes,potions;
    public CampaignPilot(NavigationMap navigation){
        this.navigation=navigation;
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)directions.add(new Vector2(x,y).nor());
    }
    public void step(RoomPlaySession scene,float dt){
        if(scene.room().getState()==RoomState.LOADING){scene.tick(dt,Vector2.Zero);return;}
        if(scene.room().getState()!=RoomState.ACTIVE)return;
        elapsed+=dt;var player=scene.player();var combat=scene.combat();var position=point(player);
        var live=scene.enemies().stream().filter(EnemyCombatEntity::isAlive).toList();if(live.isEmpty()){scene.tick(dt,Vector2.Zero);return;}
        var target=live.stream().min(Comparator.comparingDouble(e->position.dst2(point(e)))).orElseThrow();
        var targetPos=point(target);boolean mage=player instanceof RangedEntity;
        var shots=combat.projectiles().stream().filter(p->p.team()==Team.ENEMY).toList();velocities.clear();
        var nextShots=new HashMap<Long,Vector2>();
        for(var shot:shots){var p=new Vector2(shot.x(),shot.y());var previous=previousShots.get(shot.attackId());if(previous!=null)velocities.put(shot.attackId(),new Vector2(p).sub(previous).scl(1f/dt));nextShots.put(shot.attackId(),p);}
        previousShots.clear();previousShots.putAll(nextShots);
        var states=combat.enemyStates();var move=choose(scene,target,live,states,shots,mage,dt);
        var vitals=player.getVitals();var stats=player.getBaseStats();
        if(vitals.getHp()<=stats.getMaxHp()*.65f&&stats.getMaxHp()-vitals.getHp()>=35&&PotionService.use(scene,true))potions++;
        else if(vitals.getMana()<(mage?SkillDefinition.PRIMORDIAL_FLAME.mana:SkillDefinition.ASH_CLEAVE.mana)
                &&PotionService.use(scene,false))potions++;
        var dashThreat=states.stream().filter(s->s.telegraph()!=null&&s.telegraph().shape()==EnemyStateView.Shape.LINE
                        &&((s.telegraph().radius()>.5f&&s.progress()>=.94f&&position.dst2(s.telegraph().x(),s.telegraph().y())<36)
                        ||(!mage&&s.telegraph().radius()<=.5f&&s.progress()>=.92f&&position.dst2(s.telegraph().x(),s.telegraph().y())<8f)))
                .findFirst().orElse(null);
        if(dashThreat!=null&&combat.dashRemaining()==0){
            var t=dashThreat.telegraph();
            var left=new Vector2(position).sub(t.x(),t.y()).rotate90(1).nor();
            if(left.isZero())left.set(1,0);
            var tangent=scene.geometry().collision().castSegment(position,new Vector2(position).mulAdd(left,1.2f),.3f).isEmpty()
                    ?left:new Vector2(left).scl(-1);
            if(combat.requestDash(tangent)==ActionResult.SUCCESS){dashes++;scene.tick(dt,tangent);return;}
        }
        // Boss fan/ring attacks also need an evasive dash; the old pilot only reacted to LINE warnings.
        if(combat.dashRemaining()==0&&!combat.isInvulnerable())for(var shot:shots){
            var velocity=velocities.get(shot.attackId());if(velocity==null||velocity.isZero())continue;
            var relative=new Vector2(shot.x(),shot.y()).sub(position);
            float impactTime=-relative.dot(velocity)/velocity.len2();
            if(impactTime<0||impactTime>.1f||new Vector2(relative).mulAdd(velocity,impactTime).len()>shot.radius()+.3f)continue;
            var evade=new Vector2(velocity).nor().rotate90(1);if(evade.dot(move)<0)evade.scl(-1);
            if(scene.geometry().collision().castSegment(position,new Vector2(position).mulAdd(evade,1.62f),.3f).isPresent())evade.scl(-1);
            if(combat.requestDash(evade)==ActionResult.SUCCESS){dashes++;scene.tick(dt,evade);return;}
        }
        boolean clear=scene.geometry().collision().castSegment(position,targetPos,mage?.18f:0).isEmpty();
        float distance=position.dst(targetPos);
        if(clear&&distance<=(mage?9:2.2f)&&combat.skillReady()&&combat.requestSkill(new WorldPoint(targetPos.x,targetPos.y))==ActionResult.SUCCESS)skills++;
        else if(clear&&distance<=player.getEffectiveStats().getTotalAttackRange()&&combat.basicRemaining()==0
                &&combat.requestBasicAttack(target.getId())==ActionResult.SUCCESS)attacks++;
        scene.tick(dt,move);
    }
    private Vector2 choose(RoomPlaySession scene,EnemyCombatEntity target,List<EnemyCombatEntity> live,List<EnemyStateView> states,
                           List<RoomProjectiles.View> shots,boolean mage,float dt){
        var player=scene.player();var position=point(player);var targetPos=point(target);float distance=position.dst(targetPos),desired=mage?5.8f:1.23f;
        Vector2 radial=new Vector2(position).sub(targetPos);if(radial.isZero())radial.set(1,0);radial.nor();
        Vector2 tangent=new Vector2(radial).rotate90(1),goal=targetPos;
        boolean blocked=scene.geometry().collision().castSegment(position,targetPos,.3f).isPresent();
        if(blocked||distance>desired+1){
            if(elapsed>=routeAt){routeAt=elapsed+.25f;route=PathfindingBFS.findPath(position,targetPos,.6f,navigation);waypoint=0;}
            while(waypoint<route.size()&&position.dst2(route.get(waypoint))<.15f*.15f)waypoint++;
            if(waypoint<route.size())goal=route.get(waypoint);
        }
        float runSpeed=player.getEffectiveStats().getTotalRunSpeed();
        Vector2 best=Vector2.Zero;float bestScore=-Float.MAX_VALUE;
        for(Vector2 direction:directions){
            var candidate=new Vector2(direction).scl(runSpeed*((blocked||distance>desired+1)?.08f:.22f)).add(position);
            if(scene.geometry().collision().castSegment(position,candidate,.3f).isPresent())continue;
            float targetDistance=candidate.dst(targetPos);float score=-Math.abs(targetDistance-desired)*2;
            if(blocked||distance>desired+1)score=-candidate.dst(goal)*5;
            else score+=direction.dot(tangent)*1.2f;
            if(!blocked&&distance<=desired+1&&scene.geometry().collision().castSegment(candidate,targetPos,mage?.1f:0).isPresent())score-=4;
            for(var enemy:live){
                float d=candidate.dst(point(enemy));if(enemy.isMelee()&&enemy.getRole()==EnemyRole.NORMAL_MOB&&d<1.12f)score-=(1.12f-d)*25;
            }
            for(var state:states){var t=state.telegraph();if(t==null||state.progress()<.25f)continue;
                var away=new Vector2(candidate).sub(t.x(),t.y());
                if(t.shape()==EnemyStateView.Shape.CIRCLE&&away.len()<t.range()+.12f)score-=30*state.progress();
                if(t.shape()==EnemyStateView.Shape.CONE&&away.len()<t.range()+.2f
                        &&new Vector2(1,0).setAngleDeg(t.degrees()).dot(new Vector2(away).nor())>(float)Math.cos(Math.toRadians(t.cone()/2+10)))score-=60*state.progress();
                if(t.shape()==EnemyStateView.Shape.LINE&&t.radius()<=.5f){
                    var aim=new Vector2(1,0).setAngleDeg(t.degrees());
                    float along=away.dot(aim),perp=Math.abs(away.x*aim.y-away.y*aim.x),width=t.radius()+.52f;
                    if(along>0&&along<t.range()+.25f&&perp<width)score-=(width-perp)*75*state.progress();
                }
            }
            for(var shot:shots){
                var relative=new Vector2(shot.x(),shot.y()).sub(position);var velocity=velocities.get(shot.attackId());
                if(velocity==null){if(candidate.dst2(shot.x(),shot.y())<.7f*.7f)score-=40;continue;}
                var relativeVelocity=new Vector2(velocity).mulAdd(direction,-runSpeed);
                float t=relativeVelocity.len2()<.0001f?0:Math.max(0,Math.min(.3f,-relative.dot(relativeVelocity)/relativeVelocity.len2()));
                float miss=new Vector2(relative).mulAdd(relativeVelocity,t).len();
                if(miss<shot.radius()+.48f)score-=(shot.radius()+.48f-miss)*100;
            }
            if(score>bestScore){bestScore=score;best=direction;}
        }
        return new Vector2(best);
    }
    public boolean approachPortal(RoomPlaySession scene,float dt) {
        scene.tick(0,Vector2.Zero);var portal=scene.portals().getActivePortalHandle();if(portal==null)return false;
        var position=point(scene.player());if(scene.portals().canInteract(position.x,position.y))return true;
        elapsed+=dt;
        if(elapsed>=routeAt||route.isEmpty()){routeAt=elapsed+.25f;route=PathfindingBFS.findPath(position,new Vector2(portal.x(),portal.y()),.6f,navigation);waypoint=0;}
        while(waypoint<route.size()&&position.dst2(route.get(waypoint))<.15f*.15f)waypoint++;
        var goal=waypoint<route.size()?route.get(waypoint):new Vector2(portal.x(),portal.y());
        var direction=new Vector2(Math.abs(goal.x-position.x)<.05f?0:Math.signum(goal.x-position.x),Math.abs(goal.y-position.y)<.05f?0:Math.signum(goal.y-position.y)).nor();
        scene.tick(dt,direction);return scene.portals().canInteract(scene.player().getPosition().getX(),scene.player().getPosition().getY());
    }
    public static String nextPurchase(CampaignSession campaign,java.util.function.Predicate<String> purchasable) {
        // Refill consumed HP potions before saving/spending on a weapon tier in the denser roster.
        if(campaign.getHpPotions()<2&&purchasable.test("hp_potion"))return "hp_potion";
        var weapons=io.github.pyralis.economy.EconomyData.catalog().shopItems(campaign.getCharacterId()).stream()
                .filter(io.github.pyralis.economy.EconomyCatalog.Item::weapon)
                .sorted(Comparator.comparingInt(io.github.pyralis.economy.EconomyCatalog.Item::tier).reversed()).toList();
        for(var item:weapons)if(purchasable.test(item.id()))return item.id();
        return null;
    }
    private static Vector2 point(CombatEntity actor){return new Vector2(actor.getPosition().getX(),actor.getPosition().getY());}
}
