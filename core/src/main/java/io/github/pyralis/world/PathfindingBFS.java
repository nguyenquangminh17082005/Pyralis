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
        int width = map.getWidthInTiles(), height = map.getHeightInTiles();
        int sx = clamp((int)Math.floor(mobPos.x),0,width-1), sy = clamp((int)Math.floor(mobPos.y),0,height-1);
        boolean[][] visited = new boolean[width][height];
        Queue<int[]> queue = new ArrayDeque<>(); queue.add(new int[]{sx,sy}); visited[sx][sy] = true;
        while (!queue.isEmpty()) {
            int[] cell = queue.remove(); var candidate = new Vector2(cell[0]+.5f,cell[1]+.5f);
            float distance = candidate.dst(playerPos);
            if (distance >= minRange && distance <= maxRange && map.canFitAt(candidate.x,candidate.y,hitboxSize)
                    && map.hasLineOfSight(candidate,playerPos,.1f)) return candidate;
            for (int[] direction : DIRS) {
                int x = cell[0]+direction[0], y = cell[1]+direction[1];
                if (x<0 || y<0 || x>=width || y>=height || visited[x][y]) continue;
                visited[x][y] = true;
                if (map.canFitAt(x+.5f,y+.5f,hitboxSize)) queue.add(new int[]{x,y});
            }
        }
        return null;
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}