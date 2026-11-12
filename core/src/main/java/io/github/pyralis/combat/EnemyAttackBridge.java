package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.audio.CombatAudioEvent;
import io.github.pyralis.controller.EnemyAttackSink;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.EnemyCombatEntity;
import io.github.pyralis.world.CollisionWorld;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/** C's raw attacks enter B's queue/pool exactly once, without another power multiplier. */
final class EnemyAttackBridge implements EnemyAttackSink {
    private final CombatEntity player;
    private final Map<Long,CombatEntity> entities;
    private final CollisionWorld collision;
    private final CombatSystem damage;
    private final RoomProjectiles projectiles;
    private final LongSupplier attackIds;
    private final Consumer<CombatAudioEvent.Kind> audio;
    private final Map<Long,Float> lastShot = new HashMap<>();
    private float start, end, timestamp;
    EnemyAttackBridge(CombatEntity player, Map<Long,CombatEntity> entities, CollisionWorld collision,
                       CombatSystem damage, RoomProjectiles projectiles, LongSupplier attackIds, Consumer<CombatAudioEvent.Kind> audio) {
        this.player=player;this.entities=entities;this.collision=collision;this.damage=damage;this.projectiles=projectiles;this.attackIds=attackIds;this.audio=audio;
    }
    void beginStep(float start,float end) {this.start=start;this.end=end;timestamp=end;}
    @Override public void onAttackTime(float offset) { timestamp=Math.max(start,Math.min(end,start+offset)); }
    private boolean accepted(EnemyCombatEntity owner) {return owner.isAlive()&&entities.get(owner.getId())==owner&&!player.getVitals().isDead();}
    private boolean clear(EnemyCombatEntity owner) {return collision.castSegment(owner.getWorldPosition(),CombatGeometry.point(player),0).isEmpty();}
    private void hit(EnemyCombatEntity owner,int raw,DamageType type) {
        damage.queueDamage(DamageEvent.fixed(owner.getId(),player.getId(),attackIds.getAsLong(),raw,0,1,type,timestamp));
    }
    @Override public void onMeleeStrike(EnemyCombatEntity owner,int raw,DamageType type,float range) {
        if(accepted(owner)&&CombatGeometry.inRange(owner,player,range)&&clear(owner))hit(owner,raw,type);
    }
    @Override public void onConeAttack(EnemyCombatEntity owner,Vector2 direction,float angle,float range,int raw,DamageType type) {
        if(accepted(owner)&&CombatGeometry.inCone(owner,player,new Vector2(direction).nor(),range,angle)&&clear(owner))hit(owner,raw,type);
    }
    @Override public void onSpawnProjectile(EnemyCombatEntity owner,Vector2 origin,Vector2 direction,float speed,float range,float radius,int raw,DamageType type) {
        if(!accepted(owner))return;
        if(projectiles.launchRaw(owner,attackIds.getAsLong(),origin,direction,speed,radius,range,raw,type,timestamp)) {
            Float previous=lastShot.put(owner.getId(),timestamp);
            if(previous==null||Math.abs(previous-timestamp)>.000001f)audio.accept(CombatAudioEvent.Kind.ENEMY_SHOT);
        }
    }
    @Override public void onDashImpact(EnemyCombatEntity owner,int raw,DamageType type) {
        if(!accepted(owner))return;
        float half=owner.getHitboxSize()*.5f+player.getHitbox().getWidth()*.5f;
        if(Math.abs(owner.getPosition().getX()-player.getPosition().getX())<=half+.00001f
                &&Math.abs(owner.getPosition().getY()-player.getPosition().getY())<=half+.00001f&&clear(owner))hit(owner,raw,type);
    }
}
