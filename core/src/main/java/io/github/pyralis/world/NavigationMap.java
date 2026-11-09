package io.github.pyralis.world;

import com.badlogic.gdx.math.Vector2;

public interface NavigationMap {
    int getWidthInTiles();
    int getHeightInTiles();
    boolean isTileBlocked(int tileX, int tileY);

    /**
     * Xét kích thước hitbox để quái/boss không đi vào ô sát tường bị kẹt (Mục 4.4 & 10.3).
     */
    default boolean canFitAt(float centerX, float centerY, float hitboxSize) {
        float half = hitboxSize * 0.5f - 0.001f;
        int minX = (int) Math.floor(centerX - half);
        int maxX = (int) Math.floor(centerX + half);
        int minY = (int) Math.floor(centerY - half);
        int maxY = (int) Math.floor(centerY + half);

        for (int tx = minX; tx <= maxX; tx++) {
            for (int ty = minY; ty <= maxY; ty++) {
                if (tx < 0 || ty < 0 || tx >= getWidthInTiles() || ty >= getHeightInTiles() || isTileBlocked(tx, ty)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Kiểm tra đường ngắm (Line of Sight) giữa 2 điểm không bị tường chắn (Mục 4.4 & 7.4).
     */
    default boolean hasLineOfSight(Vector2 start, Vector2 end, float projectileRadius) {
        float dist = start.dst(end);
        if (dist <= 0.001f) {
            return true;
        }
        int steps = Math.max(2, (int) Math.ceil(dist / 0.2f));
        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;
            float x = start.x + (end.x - start.x) * t;
            float y = start.y + (end.y - start.y) * t;
            if (!canFitAt(x, y, Math.max(0.05f, projectileRadius * 2f))) {
                return false;
            }
        }
        return true;
    }
}