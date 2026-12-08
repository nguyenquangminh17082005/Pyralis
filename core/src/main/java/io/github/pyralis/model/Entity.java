package io.github.pyralis.model;

public abstract class Entity {
    // class truu tuong de tat ca thuc the ke thua tu no
    private long id ; // dinh danh cho mot doi tuong xuat hien
    private Position position ; // vi tri cua doi tuong do
    private Bounds hitbox ; // vi tri cua hitbox bao quanh doi tuong

    public long getId() {
        return id;
    }

    public Position getPosition() {
        return position;
    }

    public Bounds getHitbox() {
        return hitbox;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public Entity(long id , Position position , Bounds hitbox){
        this.id = id ;
        this.position =position ;
        this.hitbox = hitbox;
    }





}
