package io.github.pyralis.progression;

import io.github.pyralis.economy.EconomyCatalog;
import io.github.pyralis.economy.EconomyData;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.progression.RoomDefinition.ClearReward;
import io.github.pyralis.progression.RoomDefinition.EnemySpawnEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * D4.3: Danh muc phong va thu nhap tinh theo so mob that.
 * - room(roomId) giu dung mapPath (r2=normal-four-bars, r1/r3=normal-l-pairs, boss=boss-open)
 *   va nextChapterId (chi khac null o Boss 1 & Boss 2) nhu ban goc.
 * - roomWithPhase4Roster(roomId) / expandedComposition(chapter, roomIndex) cung cap cau hinh Phase 4:
 *   C1 = 7/7/8 (286 vang, 32 Soul), C2 = 7/8/8 (294 vang, 33 Soul), C3 = 8/8/9 (310 vang, 35 Soul).
 */
public final class RoomCatalog {
    private RoomCatalog() {}

    public record ChapterIncome(int chapter, int normalMobCount, int totalGoldBeforeSpend, int totalSouls) {}

    public static RoomDefinition room(String roomId) {
        return resolve(roomId, false);
    }

    public static RoomDefinition roomWithPhase4Roster(String roomId) {
        return resolve(roomId, true);
    }

    public static int chapterNumber(String chapterId) {
        if ("chapter_1".equals(chapterId)) return 1;
        if ("chapter_2".equals(chapterId)) return 2;
        if ("chapter_3".equals(chapterId)) return 3;
        throw new IllegalArgumentException("Unknown chapter: " + chapterId);
    }

    public static List<String> expandedComposition(int chapter, int roomIndex) {
        if (roomIndex < 1 || roomIndex > 3) {
            throw new IllegalArgumentException("Normal room index must be 1..3");
        }
        return switch (chapter) {
            case 1 -> switch (roomIndex) {
                case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer");
                case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer");
                case 3 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "cinder_archer");
                default -> throw new IllegalArgumentException();
            };
            case 2 -> switch (roomIndex) {
                case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte");
                case 2 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte");
                case 3 -> List.of("ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                default -> throw new IllegalArgumentException();
            };
            case 3 -> switch (roomIndex) {
                case 1 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte");
                case 2 -> List.of("ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                case 3 -> List.of("ash_soldier", "ash_soldier", "ash_soldier", "cinder_archer", "cinder_archer", "cinder_archer", "lost_acolyte", "lost_acolyte", "lost_acolyte");
                default -> throw new IllegalArgumentException();
            };
            default -> throw new IllegalArgumentException("Unknown chapter: " + chapter);
        };
    }

    public static ChapterIncome expectedChapterIncome(int chapter, boolean phase4Roster) {
        EconomyCatalog catalog = EconomyData.catalog();
        int totalMobs = 0;
        for (int r = 1; r <= 3; r++) {
            RoomDefinition def = create(chapter, r, phase4Roster);
            totalMobs += def.enemies().size();
        }
        int gold = totalMobs * catalog.gold(false) + 3 * catalog.clearGold() + catalog.gold(true);
        int souls = totalMobs * catalog.souls(false) + catalog.souls(true);
        return new ChapterIncome(chapter, totalMobs, gold, souls);
    }

    private static RoomDefinition resolve(String roomId, boolean phase4Roster) {
        if (roomId != null) {
            for (int chapter = 1; chapter <= 3; chapter++) {
                for (int roomIndex = 1; roomIndex <= 4; roomIndex++) {
                    String candidate = "c" + chapter + "_r" + roomIndex;
                    if (candidate.equals(roomId)) {
                        return create(chapter, roomIndex, phase4Roster);
                    }
                }
            }
        }
        throw new IllegalArgumentException("Unknown campaign room: " + roomId);
    }

    private static RoomDefinition create(int chapter, int roomIndex) {
        return create(chapter, roomIndex, false);
    }

    private static RoomDefinition create(int chapter, int roomIndex, boolean phase4Roster) {
        boolean isBoss = (roomIndex == 4);
        List<String> composition;
        if (isBoss) {
            String bossId = switch (chapter) {
                case 1 -> "warden";
                case 2 -> "priest";
                case 3 -> "old_king";
                default -> throw new IllegalArgumentException("Unknown chapter: " + chapter);
            };
            composition = List.of(bossId);
        } else {
            composition = phase4Roster
                ? expandedComposition(chapter, roomIndex)
                : EntityFactory.getStandardRoomComposition(chapter, roomIndex);
        }

        List<EnemySpawnEntry> spawns = new ArrayList<>();
        for (int i = 0; i < composition.size(); i++) {
            spawns.add(new EnemySpawnEntry(composition.get(i), "enemy-0" + (i + 1), isBoss));
        }

        String mapName;
        if (isBoss) {
            mapName = "boss-open";
        } else if (roomIndex == 2) {
            mapName = "normal-four-bars";
        } else {
            mapName = "normal-l-pairs";
        }

        String nextRoomId;
        if (!isBoss) {
            nextRoomId = "c" + chapter + "_r" + (roomIndex + 1);
        } else if (chapter < 3) {
            nextRoomId = "c" + (chapter + 1) + "_r1";
        } else {
            nextRoomId = null;
        }

        String nextChapterId = (isBoss && chapter < 3) ? ("chapter_" + (chapter + 1)) : null;
        String bossStoryId = isBoss ? ("memory_0" + chapter) : null;
        boolean isFinal = isBoss && chapter == 3;
        ClearReward clearReward = new ClearReward(isBoss ? 0 : EconomyData.catalog().clearGold());

        return new RoomDefinition(
            "c" + chapter + "_r" + roomIndex,
            "chapter_" + chapter,
            isBoss ? RoomType.BOSS : RoomType.NORMAL,
            "maps/" + mapName + ".tmx",
            "player-start",
            "portal",
            spawns,
            clearReward,
            nextRoomId,
            nextChapterId,
            bossStoryId,
            isFinal
        );
    }
}
