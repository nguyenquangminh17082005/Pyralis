package io.github.pyralis.world;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import io.github.pyralis.world.RoomTemplate.Cell;

/** Three deterministic layouts matching the agreed L-pairs, four bars and open boss room. */
public final class RoomTemplates {
    private RoomTemplates() {}
    public static List<RoomTemplate> all() {
        return List.of(normal("normal-l-pairs"), normal("normal-four-bars"), boss());
    }
    public static RoomTemplate byId(String id) {
        return all().stream().filter(room -> room.id().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown room template: " + id));
    }
    private static RoomTemplate normal(String id) {
        Set<Cell> walls = boundary(32, 20);
        if (id.equals("normal-l-pairs")) {
            line(walls, 7, 11, 7, 16); line(walls, 7, 16, 13, 16);
            line(walls, 24, 4, 24, 9); line(walls, 18, 4, 24, 4);
        } else {
            line(walls, 10, 15, 21, 15); line(walls, 10, 4, 21, 4);
            line(walls, 7, 7, 7, 12); line(walls, 24, 7, 24, 12);
        }
        return new RoomTemplate(id, 32, 20, walls, new WorldPoint(3.5f, 10.5f),
                List.of(
                        new WorldPoint(11.5f, 11.5f), // enemy-01 (Cluster 1)
                        new WorldPoint(13.5f, 12.5f), // enemy-02 (Cluster 1)
                        new WorldPoint(15.5f, 7.5f),  // enemy-03 (Cluster 2)
                        new WorldPoint(17.5f, 8.5f),  // enemy-04 (Cluster 2)
                        new WorldPoint(26.5f, 13.5f), // enemy-05 (Cluster 3)
                        new WorldPoint(28.5f, 14.5f), // enemy-06 (Cluster 3)
                        new WorldPoint(13.5f, 10.5f), // enemy-07 (Cluster 1)
                        new WorldPoint(17.5f, 6.5f),  // enemy-08 (Cluster 2)
                        new WorldPoint(26.5f, 15.5f)  // enemy-09 (Cluster 3)
                ), new WorldPoint(28.5f, 10.5f));
    }
    private static RoomTemplate boss() {
        return new RoomTemplate("boss-open", 36, 24, boundary(36, 24),
                new WorldPoint(4.5f, 12.5f), List.of(new WorldPoint(18.5f, 12.5f)),
                new WorldPoint(31.5f, 12.5f));
    }
    private static Set<Cell> boundary(int width, int height) {
        Set<Cell> walls = new LinkedHashSet<>();
        for (int x = 0; x < width; x++) { walls.add(new Cell(x, 0)); walls.add(new Cell(x, height - 1)); }
        for (int y = 0; y < height; y++) { walls.add(new Cell(0, y)); walls.add(new Cell(width - 1, y)); }
        return walls;
    }
    private static void line(Set<Cell> walls, int x0, int y0, int x1, int y1) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) walls.add(new Cell(x, y));
    }
}