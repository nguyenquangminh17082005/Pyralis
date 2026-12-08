package io.github.pyralis.world;

import com.badlogic.gdx.utils.Pool;
import io.github.pyralis.progression.TransitionContext;

import java.util.Objects;

public class PortalService {
    private final Pool<Portal> portalPool;
    private Portal activePortal;
    private int totalCreatedCount = 0;

    public PortalService() {
        this.portalPool = new Pool<Portal>(1, 2) {
            @Override
            protected Portal newObject() {
                totalCreatedCount++;
                return new Portal();
            }
        };
        Portal initial = portalPool.obtain();
        portalPool.free(initial);
    }

    public PortalHandle prepare(
        String roomId,
        String sourceChapterId,
        String nextRoomId,
        String destinationChapterId,
        float x,
        float y
    ) {
        Objects.requireNonNull(roomId, "roomId cannot be null");
        Objects.requireNonNull(sourceChapterId, "sourceChapterId cannot be null");
        Objects.requireNonNull(nextRoomId, "nextRoomId cannot be null");

        if (activePortal != null) {
            if (roomId.equals(activePortal.getRoomId())) {
                return toHandle(activePortal);
            }
            releaseActivePortal();
        }

        Portal portal = portalPool.obtain();
        String targetChapter = (destinationChapterId != null && !destinationChapterId.isBlank())
            ? destinationChapterId
            : sourceChapterId;
        portal.init(roomId, sourceChapterId, nextRoomId, targetChapter, x, y);
        activePortal = portal;
        return toHandle(portal);
    }

    public void update(float presentationDelta) {
        if (activePortal != null) {
            activePortal.updateAnimation(presentationDelta);
        }
    }

    public boolean canInteract(float playerX, float playerY) {
        return activePortal != null && activePortal.isPlayerInRange(playerX, playerY);
    }

    public TransitionContext confirmTransition(String campaignId, boolean viaShop, boolean shopUnlocked) {
        if (activePortal == null || !activePortal.isActive()) {
            throw new IllegalStateException("No active portal to transition from.");
        }
        if (viaShop && !shopUnlocked) {
            throw new IllegalStateException("Shop is still locked in current chapter.");
        }

        TransitionContext context = new TransitionContext(
            Objects.requireNonNull(campaignId),
            activePortal.getRoomId(),
            activePortal.getSourceChapterId(),
            activePortal.getNextRoomId(),
            activePortal.getDestinationChapterId(),
            viaShop
        );

        releaseActivePortal();
        return context;
    }

    public void releaseActivePortal() {
        if (activePortal != null) {
            Portal toFree = activePortal;
            activePortal = null;
            portalPool.free(toFree);
        }
    }

    public PortalHandle getActivePortalHandle() {
        return activePortal != null ? toHandle(activePortal) : null;
    }

    public PoolDebugStats getDebugStats() {
        return new PoolDebugStats(
            totalCreatedCount,
            activePortal != null ? 1 : 0,
            portalPool.getFree()
        );
    }

    private PortalHandle toHandle(Portal p) {
        return new PortalHandle(
            p.getRoomId(),
            p.getSourceChapterId(),
            p.getNextRoomId(),
            p.getDestinationChapterId(),
            p.getX(),
            p.getY(),
            p.getInteractionRadius(),
            p.getAnimationTimer()
        );
    }

    public record PortalHandle(
        String roomId,
        String sourceChapterId,
        String nextRoomId,
        String destinationChapterId,
        float x,
        float y,
        float interactionRadius,
        float animationTimer
    ) {}

    public record PoolDebugStats(int created, int active, int free) {}
}
