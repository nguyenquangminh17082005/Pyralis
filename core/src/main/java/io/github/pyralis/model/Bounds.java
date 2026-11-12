package io.github.pyralis.model;
public class Bounds{
    // class hitbox nay de nhan vat khong di xuyen tuong va lam muc tieu cho quai
    private float width ; // chieu rong cua hitbox
    private float height ; // chieu cao cua hit box
    public float getWidth() {
        return width;
    }
    public float getHeight() {
        return height;
    }

    public Bounds(float Width , float Height){
        this.width = Width;
        this.height = Height ;
    }

    public float GetLeftEdge(Position center){
        return center.getX() - (this.width/2.0f);
    }

    public float GetRightEdge(Position center){
        return center.getX() + (this.width/2.0f);
    }

    public float GetUpEdge(Position center){
        return center.getY() + (this.height /2.0f);
    }

    public float GetDownEdge(Position center){
        return center.getY() - (this.height/2.0f);
    }



}
