package io.github.pyralis.combat;

import com.badlogic.gdx.utils.Pool.Poolable;
import io.github.pyralis.model.Entity;
import io.github.pyralis.model.Position;
import io.github.pyralis.model.Team;
import io.github.pyralis.model.Bounds;


public class Projectile extends Entity implements Poolable {

    private long ownerId; // id nguoi ban (de dan khong quay lai tu gay sat thuong)
    private Team team; // phe nguoi ban (tranh friendly fire)
    private float damageCoefficient; // he so sat thuong (de DamageCalculator dung)
    private DamageType damageType; // loai sat thuong: phep hay vat ly
    private Position velocity; // vector van toc (chua toc do truc x va y)
    private float maxRange; // tam bay toi da truoc khi tu bien mat
    private float distanceTraveled; // quang duong thuc te dan da bay duoc


    public Projectile() {
        super(0, new Position(0, 0), new Bounds(0.18f, 0.18f));
        this.velocity = new Position(0, 0); // tai su dung class Position de luu vector 2D
    }

    // ham init: dung de bom du lieu vao vien dan ngay khoanh khac no duoc ban ra
    public void init(long ownerId, Team team, float damageCoefficient, DamageType damageType,
                     Position startPos, Position velocity, float maxRange) {
        this.ownerId = ownerId;
        this.team = team;
        this.damageCoefficient = damageCoefficient;
        this.damageType = damageType;
        this.setPosition(startPos); // cap nhat vi tri xuat phat cho lop entity
        this.velocity.setX(velocity.getX());
        this.velocity.setY(velocity.getY());
        this.maxRange = maxRange;
        this.distanceTraveled = 0f;
    }

    // ham bat buoc phai co cua object pool: tay trang vien dan khi no cham tuong hoac cham dich
    @Override
    public void reset() {
        this.ownerId = 0;
        this.team = null;
        this.damageCoefficient = 0f;
        this.damageType = null;
        this.velocity.setX(0f);
        this.velocity.setY(0f);
        this.maxRange = 0f;
        this.distanceTraveled = 0f;
        // da xoa sach du lieu dan cu de san sang tai su dung!
    }

    // cac ham getters co ban
    public long getOwnerId() { return ownerId; }
    public Team getTeam() { return team; }
    public float getDamageCoefficient() { return damageCoefficient; }
    public DamageType getDamageType() { return damageType; }
}
