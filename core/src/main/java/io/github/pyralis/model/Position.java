package io.github.pyralis.model;



public class Position {
    private float x ; // toa do x theo don vi tile (1 o vuong)
    private float y ; // toa do y theo don vi tile (1 o vuong)
    public void setX(float x) {
        this.x = x;
    }
    public void setY(float y) {
        this.y = y;
    }
    public float getX() {
        return x;
    }
    public float getY() {
        return y;
    }

    public Position(float X , float Y){
        this.x = X;
        this.y = Y;
    }

    public float distanceTo(Position other) {
        if (other == null) return 0f;
        float dx = this.x - other.x;
        float dy = this.y - other.y;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }





}
