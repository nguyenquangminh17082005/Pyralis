package io.github.pyralis.world;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.model.EntityFactory;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.progression.RoomCatalog;
import io.github.pyralis.progression.RoomPlaySession;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;

import static org.junit.jupiter.api.Assertions.*;

class Phase4MapAndPerfTest {

    @Test
    void normalMapsHaveNineClusterSpawnsWithClearanceAndReachability() throws Exception {
        for (String mapFile : List.of("maps/normal-l-pairs.tmx", "maps/normal-four-bars.tmx")) {
            ParsedMap parsed = parseTmx(GameAssetDirectory.locate().resolve(mapFile));
            CollisionNavigationAdapter nav = new CollisionNavigationAdapter(
                    parsed.geometry.collision(), parsed.width, parsed.height);

            assertTrue(nav.canFitAt(parsed.geometry.playerSpawn().x(), parsed.geometry.playerSpawn().y(), 0.6f),
                    "Player spawn blocked in " + mapFile);
            assertTrue(nav.canFitAt(parsed.geometry.portalSpawn().x(), parsed.geometry.portalSpawn().y(), 0.6f),
                    "Portal spawn blocked in " + mapFile);

            Vector2 playerPos = new Vector2(parsed.geometry.playerSpawn().x(), parsed.geometry.playerSpawn().y());
            Vector2 portalPos = new Vector2(parsed.geometry.portalSpawn().x(), parsed.geometry.portalSpawn().y());
            assertFalse(PathfindingBFS.findPath(playerPos, portalPos, 0.6f, nav).isEmpty(),
                    "Portal unreachable from player in " + mapFile);

            for (EntityFactory.ClusterSlot slot : EntityFactory.getNormalRoomClusterSlots()) {
                WorldPoint spawn = parsed.geometry.enemySpawns().get(slot.spawnId());
                assertNotNull(spawn, "Missing " + slot.spawnId() + " in " + mapFile);
                assertEquals(slot.x(), spawn.x(), 0.05f, "X mismatch for " + slot.spawnId());
                assertEquals(slot.y(), spawn.y(), 0.05f, "Y mismatch for " + slot.spawnId());
                assertTrue(nav.canFitAt(spawn.x(), spawn.y(), 0.6f),
                        "Enemy spawn blocked: " + slot.spawnId() + " in " + mapFile);
                assertFalse(PathfindingBFS.findPath(playerPos, new Vector2(spawn.x(), spawn.y()), 0.6f, nav).isEmpty(),
                        "Enemy unreachable: " + slot.spawnId() + " in " + mapFile);
            }
        }
    }

    @Test
    void missingSpawnMarkerThrowsClearException() throws Exception {
        ParsedMap parsed = parseTmx(GameAssetDirectory.locate().resolve("maps/normal-l-pairs.tmx"));
        Map<String, WorldPoint> incomplete = new LinkedHashMap<>(parsed.geometry.enemySpawns());
        incomplete.remove("enemy-09");
        RoomGeometry brokenGeometry = new RoomGeometry(
                parsed.geometry.collision(),
                parsed.geometry.playerSpawn(),
                incomplete,
                parsed.geometry.portalSpawn()
        );

        CampaignSession campaign = new CampaignSession(new ProfileDto());
        campaign.startNewCampaign("fighter", "chapter_3", "c3_r3", "sword_bronze", new VitalsDto(120, 40, 100));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            try (RoomPlaySession ignored = new RoomPlaySession(
                    campaign, RoomCatalog.room("c3_r3"), brokenGeometry, null)) {
                fail("Should fail when enemy-09 is missing");
            }
        });
        assertTrue(ex.getMessage().contains("Missing spawn: enemy-09"));
    }

    @Test
    void heaviestRoomNineEnemiesPerformanceAndRepeatedReloadStayStable() throws Exception {
        ParsedMap parsed = parseTmx(GameAssetDirectory.locate().resolve("maps/normal-l-pairs.tmx"));
        CollisionNavigationAdapter nav = new CollisionNavigationAdapter(
                parsed.geometry.collision(), parsed.width, parsed.height);

        // 1. Lap mo/dong phong 30 lan (Retry/doi phong) kiem tra on dinh
        for (int i = 0; i < 30; i++) {
            CampaignSession campaign = new CampaignSession(new ProfileDto());
            campaign.startNewCampaign("mage", "chapter_3", "c3_r3", "staff_bronze", new VitalsDto(85, 100, 80));
            try (RoomPlaySession session = new RoomPlaySession(
                    campaign, RoomCatalog.room("c3_r3"), parsed.geometry, null, null, nav)) {
                assertEquals(9, session.enemies().size());
                session.tick(0.9f, new Vector2(1, 0));
            }
        }

        // 2. Do 300 tick lien tuc tren phong dong nhat (c3_r3 - 9 quai)
        CampaignSession campaign = new CampaignSession(new ProfileDto());
        campaign.startNewCampaign("fighter", "chapter_3", "c3_r3", "sword_bronze", new VitalsDto(120, 40, 100));
        double[] tickMs = new double[300];
        try (RoomPlaySession session = new RoomPlaySession(
                campaign, RoomCatalog.room("c3_r3"), parsed.geometry, null, null, nav)) {
            session.tick(0.85f, Vector2.Zero); // qua LOADING
            for (int i = 0; i < tickMs.length; i++) {
                long t0 = System.nanoTime();
                session.tick(1f / 60f, new Vector2(i % 2 == 0 ? 1f : -1f, 0f));
                tickMs[i] = (System.nanoTime() - t0) / 1_000_000.0;
            }
        }

        Arrays.sort(tickMs);
        double p95 = tickMs[(int) (tickMs.length * 0.95)];
        double p99 = tickMs[(int) (tickMs.length * 0.99)];
        System.out.printf(Locale.ROOT, "[A4.2 Perf c3_r3 9 mobs] P95=%.3f ms, P99=%.3f ms%n", p95, p99);
        assertTrue(p99 < 16.67, "P99 tick exceeded 16.67ms frame budget: " + p99);
    }

    private record ParsedMap(int width, int height, RoomGeometry geometry) {}

    private static ParsedMap parseTmx(Path path) throws Exception {
        String xml = Files.readString(path, StandardCharsets.UTF_8);
        int width = extractInt(xml, "<map[^>]*\\bwidth=\"(\\d+)\"");
        int height = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int tileSize = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");

        Pattern wallPattern = Pattern.compile(
                "<layer\\s+name=\"walls\"[^>]*>\\s*<data\\s+encoding=\"csv\">([\\s\\S]*?)</data>");
        Matcher wm = wallPattern.matcher(xml);
        assertTrue(wm.find(), "Missing walls layer");
        String[] tokens = wm.group(1).trim().split("[,\\s]+");
        boolean[][] solid = new boolean[width][height];
        for (int i = 0; i < width * height; i++) {
            int tx = i % width;
            int tyTopDown = i / width;
            int tyBottomUp = height - 1 - tyTopDown;
            solid[tx][tyBottomUp] = Integer.parseInt(tokens[i]) != 0;
        }

        WorldPoint player = singleObject(xml, "player_spawn", height, tileSize);
        WorldPoint portal = singleObject(xml, "portal_spawn", height, tileSize);
        Map<String, WorldPoint> enemies = namedObjects(xml, "enemy_spawns", height, tileSize);

        return new ParsedMap(width, height,
                new RoomGeometry(new GridCollisionWorld(width, height, solid), player, enemies, portal));
    }

    private static WorldPoint singleObject(String xml, String group, int heightTiles, int tileSize) {
        Map<String, WorldPoint> map = namedObjects(xml, group, heightTiles, tileSize);
        assertEquals(1, map.size(), "Expected 1 object in " + group);
        return map.values().iterator().next();
    }

    private static Map<String, WorldPoint> namedObjects(String xml, String group, int heightTiles, int tileSize) {
        Pattern gp = Pattern.compile("<objectgroup[^>]*\\bname=\"" + group + "\"[^>]*>([\\s\\S]*?)</objectgroup>");
        Matcher gm = gp.matcher(xml);
        assertTrue(gm.find(), "Missing objectgroup " + group);
        Matcher om = Pattern.compile(
                "<object[^>]*\\bname=\"([^\"]+)\"[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*\\bwidth=\"([\\d.]+)\"[^>]*\\bheight=\"([\\d.]+)\"")
                .matcher(gm.group(1));
        Map<String, WorldPoint> result = new LinkedHashMap<>();
        while (om.find()) {
            String name = om.group(1);
            float x = Float.parseFloat(om.group(2));
            float y = Float.parseFloat(om.group(3));
            float w = Float.parseFloat(om.group(4));
            float h = Float.parseFloat(om.group(5));
            float worldX = (x + w / 2f) / tileSize;
            float worldY = heightTiles - (y + h / 2f) / tileSize;
            result.put(name, new WorldPoint(worldX, worldY));
        }
        return result;
    }

    private static int extractInt(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        assertTrue(m.find(), "Missing attribute " + regex);
        return Integer.parseInt(m.group(1));
    }
}