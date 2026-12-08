package io.github.pyralis.progression;

public record TransitionContext(
    String campaignId,
    String sourceRoomId,
    String sourceChapterId,
    String nextRoomId,
    String destinationChapterId,
    boolean viaShop
) {
    public boolean isCrossChapter() {
        return destinationChapterId != null && !destinationChapterId.equals(sourceChapterId);
    }
}
