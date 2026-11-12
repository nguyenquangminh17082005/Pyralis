package io.github.pyralis.combat;

public class DamageEvent {
    private long attackerId ; // id cua nguoi tung don danh
    private long targetId ; // id cua nguoi bi danh
    private float damageCoefficient ; // he so sat thuong cua chieu thuc
    private DamageType damageType ; // kieu tan cong dam hay phep
    private float timestamp ; // thoi gian xay ra su kien tan cong

    public long getAttackerId() {
        return attackerId;
    }

    public long getTargetId() {
        return targetId;
    }

    public float getDamageCoefficient() {
        return damageCoefficient;
    }

    public DamageType getDamageType() {
        return damageType;
    }

    public float getTimestamp() {
        return timestamp;
    }

    public DamageEvent(long attackerId , long targetId , float damageCoefficient ,
        DamageType damageType , float timestamp
    ){
        this.attackerId = attackerId ;
        this.targetId = targetId ;
        this.damageCoefficient = damageCoefficient ;
        this.damageType = damageType;
        this.timestamp = timestamp;
    }


}
