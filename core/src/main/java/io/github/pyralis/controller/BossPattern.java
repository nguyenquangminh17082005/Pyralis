package io.github.pyralis.controller;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.model.EnemyCombatEntity;

/** Fixed raw values from SPEC 4.3, independent from attack power and chapter scaling. */
public record BossPattern(Kind kind, int damage, int projectiles) {
    public enum Kind { CONE, DASH, FAN, RING }
    public static BossPattern of(String boss, int index) {
        return switch (boss) {
            case "warden" -> index == 0 ? new BossPattern(Kind.CONE,16,0) : new BossPattern(Kind.DASH,20,0);
            case "priest" -> index == 0 ? new BossPattern(Kind.FAN,12,3) : new BossPattern(Kind.RING,10,8);
            case "old_king" -> switch(index) {
                case 0 -> new BossPattern(Kind.FAN,12,5); case 1 -> new BossPattern(Kind.DASH,22,0); default -> new BossPattern(Kind.RING,10,8);
            };
            default -> throw new IllegalArgumentException("Unknown boss: " + boss);
        };
    }
    public void fire(EnemyCombatEntity boss, Vector2 aim, EnemyAttackSink sink) {
        if (kind == Kind.CONE) { sink.onConeAttack(boss,new Vector2(aim),90,2.2f,damage,DamageType.PHYSICAL); return; }
        if (kind == Kind.DASH) return;
        float angle = aim.angleDeg();
        for (int i=0;i<projectiles;i++) {
            float degrees = kind == Kind.RING ? i * 360f / projectiles : angle + (i - (projectiles - 1) / 2f) * 15f;
            sink.onSpawnProjectile(boss,boss.getWorldPosition(),new Vector2(1,0).setAngleDeg(degrees),5,10,.16f,damage,DamageType.MAGICAL);
        }
    }
    public String labelVi() { return switch(kind) { case CONE -> "Chém quạt"; case DASH -> "Lao thẳng"; case FAN -> "Bắn quạt"; case RING -> "Vòng đạn"; }; }
}
