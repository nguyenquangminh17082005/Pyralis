package io.github.pyralis.progression;

import java.util.List;

/**
 * D5 (Option 4x4 Trap): Cau hinh bay 4x4 mac dinh cho tung phong (map 32x18 tile, 32px/tile).
 * - Dat cach xa player-start (x=104, y=296) va portal (x=904, y=296), tranh chan tuong map.
 * - Ho tro tao nhanh tu Tiled object (A5) hoac lay preset mac dinh theo roomId.
 */
public final class RoomHazardPresets {
    public static final int STANDARD_MAP_WIDTH_TILES = 32;
    public static final int STANDARD_MAP_HEIGHT_TILES = 18;
    public static final float STANDARD_PLAYER_SPAWN_X = 104f;
    public static final float STANDARD_PLAYER_SPAWN_Y = 296f;
    public static final float STANDARD_PORTAL_SPAWN_X = 904f;
    public static final float STANDARD_PORTAL_SPAWN_Y = 296f;
    public static final float SAFE_SPAWN_RADIUS_WORLD = 96f;

    private RoomHazardPresets() {}

    public static int damageForChapter(int chapter) {
        return switch (chapter) {
            case 1 -> 8;
            case 2 -> 10;
            case 3 -> 12;
            default -> throw new IllegalArgumentException("Unknown chapter: " + chapter);
        };
    }

    public static List<HazardZone4x4> forRoom(String roomId) {
        RoomDefinition def = RoomCatalog.room(roomId);
        int chapter = RoomCatalog.chapterNumber(def.chapterId());
        int dmg = damageForChapter(chapter);

        List<HazardZone4x4> zones = switch (roomId) {
            // Phong thuong 1 & 3 (normal-l-pairs): 1 bay 4x4 trung tam (C1), 2 bay so le (C2/C3)
            case "c1_r1" -> List.of(
                HazardZone4x4.standard("trap_c1_r1_01", "spike_4x4", 14, 7, 0.5f, dmg)
            );
            case "c1_r2" -> List.of(
                HazardZone4x4.standard("trap_c1_r2_01", "spike_4x4", 14, 7, 0.8f, dmg)
            );
            case "c1_r3" -> List.of(
                HazardZone4x4.standard("trap_c1_r3_01", "spike_4x4", 14, 7, 0.4f, dmg)
            );
            case "c2_r1", "c2_r3" -> List.of(
                HazardZone4x4.standard("trap_" + roomId + "_01", "ember_4x4", 11, 7, 0.4f, dmg),
                HazardZone4x4.standard("trap_" + roomId + "_02", "ember_4x4", 18, 7, 1.9f, dmg)
            );
            case "c2_r2" -> List.of(
                HazardZone4x4.standard("trap_c2_r2_01", "ember_4x4", 14, 7, 0.6f, dmg)
            );
            case "c3_r1", "c3_r3" -> List.of(
                HazardZone4x4.standard("trap_" + roomId + "_01", "ember_4x4", 11, 6, 0.3f, dmg),
                HazardZone4x4.standard("trap_" + roomId + "_02", "ember_4x4", 18, 8, 1.8f, dmg)
            );
            case "c3_r2" -> List.of(
                HazardZone4x4.standard("trap_c3_r2_01", "ember_4x4", 14, 7, 0.5f, dmg)
            );
            // Phong boss: giu san rong thoang de khong de telegraph boss; chi dat 2 goc ngoai o C2/C3 neu bat
            case "c1_r4" -> List.of();
            case "c2_r4" -> List.of(
                HazardZone4x4.standard("trap_c2_boss_01", "ember_4x4", 14, 2, 1.5f, dmg)
            );
            case "c3_r4" -> List.of(
                HazardZone4x4.standard("trap_c3_boss_01", "ember_4x4", 14, 2, 1.0f, dmg),
                HazardZone4x4.standard("trap_c3_boss_02", "ember_4x4", 14, 12, 2.5f, dmg)
            );
            default -> List.of();
        };

        HazardZone4x4.validateLayout(
            zones,
            STANDARD_MAP_WIDTH_TILES,
            STANDARD_MAP_HEIGHT_TILES,
            STANDARD_PLAYER_SPAWN_X,
            STANDARD_PLAYER_SPAWN_Y,
            STANDARD_PORTAL_SPAWN_X,
            STANDARD_PORTAL_SPAWN_Y,
            SAFE_SPAWN_RADIUS_WORLD
        );
        return zones;
    }
}
