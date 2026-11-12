package io.github.pyralis.progression;

import io.github.pyralis.model.EntityFactory;
import java.util.ArrayList;
import java.util.List;

/** Maps campaign IDs to authored maps and C's agreed six/seven/one enemy definitions. */
public final class RoomCatalog {
    private RoomCatalog() {}
    public static RoomDefinition room(String id) {
        for (int chapter = 1; chapter <= 3; chapter++) {
            for (int index = 1; index <= 4; index++) {
                if (id.equals("c" + chapter + "_r" + index)) return create(chapter, index);
            }
        }
        throw new IllegalArgumentException("Unknown campaign room: " + id);
    }
    public static int chapterNumber(String chapterId) {
        return switch (chapterId) {
            case "chapter_1" -> 1; case "chapter_2" -> 2; case "chapter_3" -> 3;
            default -> throw new IllegalArgumentException("Unknown chapter: " + chapterId);
        };
    }
    private static RoomDefinition create(int chapter, int index) {
        boolean boss = index == 4;
        List<String> definitions = boss ? List.of(switch (chapter) {
            case 1 -> "warden"; case 2 -> "priest"; default -> "old_king";
        }) : EntityFactory.getStandardRoomComposition(chapter, index);
        List<RoomDefinition.EnemySpawnEntry> entries = new ArrayList<>();
        for (int i = 0; i < definitions.size(); i++) {
            entries.add(new RoomDefinition.EnemySpawnEntry(definitions.get(i), "enemy-0" + (i + 1), boss));
        }
        String template = boss ? "boss-open" : index == 2 ? "normal-four-bars" : "normal-l-pairs";
        String next = !boss ? "c" + chapter + "_r" + (index + 1)
                : chapter < 3 ? "c" + (chapter + 1) + "_r1" : null;
        return new RoomDefinition("c" + chapter + "_r" + index, "chapter_" + chapter,
                boss ? RoomType.BOSS : RoomType.NORMAL, "maps/" + template + ".tmx",
                "player-start", "portal", entries,
                new RoomDefinition.ClearReward(boss ? 0 : io.github.pyralis.economy.EconomyData.catalog().clearGold()), next,
                boss && chapter < 3 ? "chapter_" + (chapter + 1) : null,
                boss ? "memory_0" + chapter : null, boss && chapter == 3);
    }
}
