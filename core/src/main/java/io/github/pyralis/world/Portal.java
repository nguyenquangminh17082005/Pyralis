package io.github.pyralis.world;

import com.badlogic.gdx.utils.Pool;

public class Portal implements Pool.Poolable {
    public static final float DEFAULT_INTERACTION_RADIUS = 1.25f;

    private String roomId;
    private String sourceChapterId;
    private String nextRoomId;
    private String destinationChapterId;
    private float x;
    private float y;
    private float interactionRadius = DEFAULT_INTERACTION_RADIUS;
    private float animationTimer;
    private boolean active;

    public Portal() {
        reset();
    }

    public void init(
        String roomId,
        String sourceChapterId,
        String nextRoomId,
        String destinationChapterId,
        float x,
        float y
    ) {
        this.roomId = roomId;
        this.sourceChapterId = sourceChapterId;
        this.nextRoomId = nextRoomId;
        this.destinationChapterId = destinationChapterId;
        this.x = x;
        this.y = y;
        this.interactionRadius = DEFAULT_INTERACTION_RADIUS;
        this.animationTimer = 0f;
        this.active = true;
    }

    public void updateAnimation(float presentationDelta) {
        if (active) {
            animationTimer += presentationDelta;
        }
    }

    public boolean isPlayerInRange(float playerX, float playerY) {
        if (!active) return false;
        float dx = playerX - x;
        float dy = playerY - y;
        return (dx * dx + dy * dy) <= (interactionRadius * interactionRadius);
    }

    @Override
    public void reset() {
        this.roomId = null;
        this.sourceChapterId = null;
        this.nextRoomId = null;
        this.destinationChapterId = null;
        this.x = 0f;
        this.y = 0f;
        this.interactionRadius = DEFAULT_INTERACTION_RADIUS;
        this.animationTimer = 0f;
        this.active = false;
    }

    public String getRoomId() { return roomId; }
    public String getSourceChapterId() { return sourceChapterId; }
    public String getNextRoomId() { return nextRoomId; }
    public String getDestinationChapterId() { return destinationChapterId; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getInteractionRadius() { return interactionRadius; }
    public float getAnimationTimer() { return animationTimer; }
    public boolean isActive() { return active; }
}
