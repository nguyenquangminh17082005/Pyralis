package io.github.pyralis.world;

import java.util.List;
import java.util.Set;

/** Authoring source for generated TMX assets, never an alternative runtime collision world. */
public record RoomTemplate(String id, int width, int height, Set<Cell> walls,
                           WorldPoint player, List<WorldPoint> enemies, WorldPoint portal) {
    public record Cell(int x, int y) {}
    public RoomTemplate {
        walls = Set.copyOf(walls);
        enemies = List.copyOf(enemies);
    }
    public boolean wall(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height || walls.contains(new Cell(x, y));
    }
}
