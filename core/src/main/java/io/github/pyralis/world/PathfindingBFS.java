package io.github.pyralis.world;

import com.badlogic.gdx.math.Vector2;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

public final class PathfindingBFS {
    private static final int[][] DIRS = {{0, 1}, {0, -1}, {-1, 0}, {1, 0}};

    private PathfindingBFS() {}

    public static List<Vector2> findPath(
            Vector2 startPos,
            Vector2 targetPos,
            float hitboxSize,
            NavigationMap map
    ) {
        int width = map.getWidthInTiles();
        int height = map.getHeightInTiles();
        int startX = clamp((int) Math.floor(startPos.x), 0, width - 1);
        int startY = clamp((int) Math.floor(startPos.y), 0, height - 1);
        int targetX = clamp((int) Math.floor(targetPos.x), 0, width - 1);
        int targetY = clamp((int) Math.floor(targetPos.y), 0, height - 1);

        if (startX == targetX && startY == targetY) {
            return Collections.emptyList();
        }

        boolean[][] visited = new boolean[width][height];
        int[][][] parent = new int[width][height][2];
        Queue<int[]> queue = new ArrayDeque<>();

        queue.add(new int[]{startX, startY});
        visited[startX][startY] = true;
        boolean found = false;

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int cx = curr[0];
            int cy = curr[1];

            if (cx == targetX && cy == targetY) {
                found = true;
                break;
            }

            for (int[] d : DIRS) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height && !visited[nx][ny]) {
                    if (map.canFitAt(nx + 0.5f, ny + 0.5f, hitboxSize)) {
                        visited[nx][ny] = true;
                        parent[nx][ny][0] = cx;
                        parent[nx][ny][1] = cy;
                        queue.add(new int[]{nx, ny});
                    }
                }
            }
        }

        if (!found) {
            return Collections.emptyList();
        }

        List<Vector2> reversed = new ArrayList<>();
        int cx = targetX;
        int cy = targetY;
        while (cx != startX || cy != startY) {
            reversed.add(new Vector2(cx + 0.5f, cy + 0.5f));
            int px = parent[cx][cy][0];
            int py = parent[cx][cy][1];
            cx = px;
            cy = py;
        }
        Collections.reverse(reversed);
        return reversed;
    }

    /**
     * Hỗ trợ Cung Thủ / Tu Sĩ tìm ô giữ khoảng cách (4-6 tile) có đường ngắm tới người chơi (Mục 4.4).
     */
    public static Vector2 findRangedPositionTile(
            Vector2 mobPos,
            Vector2 playerPos,
            float minRange,
            float maxRange,
            float hitboxSize,
            NavigationMap map
    ) {
        int width = map.getWidthInTiles();
        int height = map.getHeightInTiles();
        int px = (int) Math.floor(playerPos.x);
        int py = (int) Math.floor(playerPos.y);
        int radius = (int) Math.ceil(maxRange);

        Vector2 bestTile = null;
        float bestDistToMob = Float.MAX_VALUE;

        for (int tx = Math.max(0, px - radius); tx <= Math.min(width - 1, px + radius); tx++) {
            for (int ty = Math.max(0, py - radius); ty <= Math.min(height - 1, py + radius); ty++) {
                Vector2 candidate = new Vector2(tx + 0.5f, ty + 0.5f);
                float distToPlayer = candidate.dst(playerPos);
                if (distToPlayer >= minRange && distToPlayer <= maxRange) {
                    if (map.canFitAt(candidate.x, candidate.y, hitboxSize)
                            && map.hasLineOfSight(candidate, playerPos, 0.1f)) {
                        float distToMob = candidate.dst(mobPos);
                        if (distToMob < bestDistToMob) {
                            bestDistToMob = distToMob;
                            bestTile = candidate;
                        }
                    }
                }
            }
        }
        return bestTile;
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}