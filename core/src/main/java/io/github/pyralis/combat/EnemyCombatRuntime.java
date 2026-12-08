package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.audio.CombatAudioEvent;
import io.github.pyralis.controller.*;
import io.github.pyralis.model.*;
import io.github.pyralis.world.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** Room-owned AI runs for every enemy, independently of camera visibility. */
final class EnemyCombatRuntime implements AutoCloseable {
    private static final class Entry {
        final EnemyCombatEntity enemy;final MobController mob;final BossController boss;
        String state="";float since;boolean moving;float facing;
        Entry(EnemyCombatEntity enemy) {this.enemy=enemy;boolean boss=enemy.getRole()==EnemyRole.BOSS;this.boss=boss?new BossController(enemy):null;mob=boss?null:new MobController(enemy);}
    }
    private final CombatEntity player;
    private final List<EnemyCombatEntity> enemies;
    private final List<Entry> entries=new ArrayList<>();
    private final NavigationMap navigation;
    private final EnemyAttackBridge sink;
    private final Consumer<CombatAudioEvent.Kind> audio;
    private float time;
    private boolean stopped;
    EnemyCombatRuntime(CombatEntity player,List<EnemyCombatEntity> enemies,NavigationMap navigation,CollisionWorld collision,
                       Map<Long,CombatEntity> entities,CombatSystem damage,RoomProjectiles projectiles,LongSupplier ids,Consumer<CombatAudioEvent.Kind> audio) {
        this.player=player;this.enemies=List.copyOf(enemies);this.navigation=navigation;this.audio=audio;
        sink=new EnemyAttackBridge(player,entities,collision,damage,projectiles,ids,audio);
        enemies.stream().sorted(Comparator.comparingLong(CombatEntity::getId)).forEach(enemy->entries.add(new Entry(enemy)));
    }
    void update(float start,float end) {
        if(stopped)return;time=end;
        for(Entry entry:entries) {
            var before=entry.enemy.getWorldPosition();String previous=entry.state;
            if(entry.boss!=null&&entry.enemy.isAlive()&&previous.isEmpty())audio.accept(CombatAudioEvent.Kind.BOSS_WARNING);
            sink.beginStep(start,end);
            if(entry.boss!=null)entry.boss.update(end-start,CombatGeometry.point(player),navigation,sink);
            else entry.mob.update(end-start,CombatGeometry.point(player),enemies,navigation,sink);
            String state=state(entry);
            if(!state.equals(previous)) {
                entry.since=end;
                if(entry.boss!=null&&state.equals("TELEGRAPH")&&!previous.isEmpty())audio.accept(CombatAudioEvent.Kind.BOSS_WARNING);
            }
            entry.state=state;Vector2 travel=entry.enemy.getWorldPosition().sub(before);entry.moving=travel.len2()>.0000001f;
            Vector2 direction=entry.boss!=null?entry.boss.getLockedAimDir():entry.mob.getLockedAimDir();
            if(entry.moving&&state.equals("CHASE_OR_POSITION"))direction=travel;
            entry.facing=direction.angleDeg();
        }
    }
    private static String state(Entry entry) {return !entry.enemy.isAlive()?"DEAD":entry.boss!=null?entry.boss.getState().name():entry.mob.getState().name();}
    List<EnemyStateView> views() {
        List<EnemyStateView> result=new ArrayList<>();
        for(Entry e:entries) {
            String state=state(e);float age=Math.max(0,time-e.since),progress=e.boss!=null?e.boss.getTelegraphProgress():e.mob.getTelegraphProgress();
            String animation;String pattern=e.boss!=null?e.boss.getPattern().labelVi():"";
            if(e.boss==null)animation=switch(state){case "TELEGRAPH"->"telegraph";case "RECOVER"->age<.2f?"attack":"recover";default->e.moving&&!stopped?"walk":"idle";};
            else {
                var kind=e.boss.getPattern().kind();
                String prefix=kind==BossPattern.Kind.DASH||("priest".equals(e.enemy.getDefinitionId())&&kind==BossPattern.Kind.RING)?"secondary":"primary";
                animation=switch(state){case "TELEGRAPH"->prefix+"Telegraph";case "ATTACK"->prefix+"Attack";case "RECOVER"->prefix+(age<.2f?"Attack":"Recover");default->"idle";};
            }
            result.add(new EnemyStateView(e.enemy.getId(),state,e.boss!=null&&e.boss.isPhase2(),pattern,animation,age,
                    state.equals("TELEGRAPH")?progress:-1,e.facing,!stopped&&state.equals("TELEGRAPH")?warning(e):null));
        }
        return List.copyOf(result);
    }
    private EnemyStateView.Telegraph warning(Entry entry) {
        var position=entry.enemy.getWorldPosition();EnemyStateView.Shape shape;float range,cone=0,radius=0;int rays=1;
        if(entry.boss==null) {
            shape=entry.enemy.isMelee()?EnemyStateView.Shape.CIRCLE:EnemyStateView.Shape.LINE;range=entry.enemy.getAttackRange();radius=entry.mob.projectileRadius();
        }else {
            var pattern=entry.boss.getPattern();rays=pattern.projectiles();
            shape=switch(pattern.kind()){case CONE->EnemyStateView.Shape.CONE;case DASH->EnemyStateView.Shape.LINE;case FAN->EnemyStateView.Shape.FAN;case RING->EnemyStateView.Shape.RING;};
            range=pattern.kind()==BossPattern.Kind.CONE?2.2f:pattern.kind()==BossPattern.Kind.DASH?5:10;
            cone=pattern.kind()==BossPattern.Kind.CONE?90:Math.max(0,rays-1)*15;
            radius=pattern.kind()==BossPattern.Kind.DASH?entry.enemy.getHitboxSize()*.5f:.16f;
        }
        return new EnemyStateView.Telegraph(shape,position.x,position.y,entry.facing,range,cone,rays,radius);
    }
    void stop() {stopped=true;}
    @Override public void close() {stopped=true;entries.clear();}
}
