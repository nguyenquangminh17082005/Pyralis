package io.github.pyralis.world;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.controller.HazardCycleController;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.*;

import static org.junit.jupiter.api.Assertions.*;

class Phase5HazardLayoutTest {

    @Test
    void hazard4x4InNormalFourBarsIsClearAndPreservesEscapePath() throws Exception {
        Path path = GameAssetDirectory.locate().resolve("maps/normal-four-bars.tmx");
        String xml = Files.readString(path, StandardCharsets.UTF_8);

        int w = extractInt(xml, "<map[^>]*\\bwidth=\"(\\d+)\"");
        int h = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int ts = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");

        boolean[][] solid = parseWalls(xml, w, h);
        GridCollisionWorld collision = new GridCollisionWorld(w, h, solid);
        WorldPoint player = parseGroup(xml, "player_spawn", h, ts).values().iterator().next();
        WorldPoint portal = parseGroup(xml, "portal_spawn", h, ts).values().iterator().next();
        Map<String, WorldPoint> enemies = parseGroup(xml, "enemy_spawns", h, ts);
        List<HazardZone> hazards = parseHazards(xml, h, ts);

        assertEquals(1, hazards.size(), "Phai co dung 1 vung bay 4x4 trong normal-four-bars.tmx");
        HazardZone zone = hazards.get(0);
        io.github.pyralis.controller.HazardMovementConfig.chapter2Room2().validate(zone, collision);
        var campaign = new io.github.pyralis.progression.CampaignSession(
                new io.github.pyralis.persistence.SaveDtos.ProfileDto());
        campaign.startNewCampaign("fighter", "chapter_2", "c2_r2", "sword_bronze",
                new io.github.pyralis.persistence.SaveDtos.VitalsDto(120, 40, 100));
        try (var session = new io.github.pyralis.progression.RoomPlaySession(campaign,
                io.github.pyralis.progression.RoomCatalog.room("c2_r2"),
                new RoomGeometry(collision, player, enemies, portal, hazards), null)) {
            // Real RoomPlaySession wiring, with actual TMX geometry; AI omitted for this movement fixture.
            while (session.room().getState() == io.github.pyralis.progression.RoomState.LOADING)
                session.tick(1f / 60f, Vector2.Zero);
            assertEquals(HazardCycleController.DEFAULT_DYNAMIC_HAZARD_COUNT, session.hazardStates().size());
            var before = session.hazardStates().getFirst().zone();
            boolean relocatedNearEntry = false;
            for (int i = 0; i < 180; i++) {
                session.tick(1f / 60f, Vector2.Zero);
                for (var state : session.hazardStates()) {
                    assertEquals(HazardCycleController.HAZARD_SIZE_TILES, state.zone().width(), 1e-4f);
                    assertEquals(HazardCycleController.HAZARD_SIZE_TILES, state.zone().height(), 1e-4f);
                    assertFalse(collision.isBlocked(state.zone().bounds()));
                    if ((state.isWarning() || state.isActive()) && state.zone().x() < before.x()) {
                        relocatedNearEntry = true;
                    }
                }
            }
            assertTrue(relocatedNearEntry, "Runtime 3x3 trap must relocate near the player at the left entry");
            var paused = session.hazardStates();
            session.setGameplayBlocked(true);
            session.tick(5f, Vector2.Zero);
            assertEquals(paused, session.hazardStates());
        }
        assertEquals(4f, zone.width(), 0.01f);
        assertEquals(4f, zone.height(), 0.01f);
        assertFalse(collision.isBlocked(zone.bounds()), "Bay 4x4 khong duoc dinh tuong");
        assertFalse(zone.contains(player.x(), player.y()), "Bay 4x4 khong duoc de player-start");
        assertFalse(zone.contains(portal.x(), portal.y()), "Bay 4x4 khong duoc de portal");
        for (var entry : enemies.entrySet()) {
            assertFalse(zone.contains(entry.getValue().x(), entry.getValue().y()),
                    "Bay 4x4 khong duoc de " + entry.getKey());
        }

        // Coi tam vung 4x4 nhu vat can de kiem chung van con duong thoat player -> portal
        boolean[][] withHazardBlocked = new boolean[w][h];
        for (int x = 0; x < w; x++) System.arraycopy(solid[x], 0, withHazardBlocked[x], 0, h);
        for (int x = (int) zone.x(); x < (int) (zone.x() + zone.width()); x++)
            for (int y = (int) zone.y(); y < (int) (zone.y() + zone.height()); y++)
                withHazardBlocked[x][y] = true;

        CollisionNavigationAdapter nav = new CollisionNavigationAdapter(
                new GridCollisionWorld(w, h, withHazardBlocked), w, h);
        List<Vector2> escapePath = PathfindingBFS.findPath(
                new Vector2(player.x(), player.y()), new Vector2(portal.x(), portal.y()), 0.6f, nav);
        assertFalse(escapePath.isEmpty(), "Phai con duong thoat tu player den portal khi bay 4x4 kich hoat");

        // In luoi ASCII de nhom duyet nhanh
        StringBuilder grid = new StringBuilder("\n[A5.1 Grid normal-four-bars.tmx - H=Hazard 4x4, P=Player, O=Portal, E=Enemy]\n");
        for (int y = h - 1; y >= 0; y--) {
            for (int x = 0; x < w; x++) {
                char c = solid[x][y] ? '#' : '.';
                if (zone.contains(x + 0.5f, y + 0.5f)) c = 'H';
                if ((int) player.x() == x && (int) player.y() == y) c = 'P';
                if ((int) portal.x() == x && (int) portal.y() == y) c = 'O';
                for (WorldPoint e : enemies.values())
                    if ((int) e.x() == x && (int) e.y() == y) c = 'E';
                grid.append(c);
            }
            grid.append('\n');
        }
        System.out.println(grid);
    }

    private static boolean[][] parseWalls(String xml, int w, int h) {
        Matcher m = Pattern.compile("<layer\\s+name=\"walls\"[^>]*>\\s*<data\\s+encoding=\"csv\">([\\s\\S]*?)</data>").matcher(xml);
        assertTrue(m.find());
        String[] tok = m.group(1).trim().split("[,\\s]+");
        boolean[][] solid = new boolean[w][h];
        for (int i = 0; i < w * h; i++) solid[i % w][h - 1 - (i / w)] = Integer.parseInt(tok[i]) != 0;
        return solid;
    }

    private static Map<String, WorldPoint> parseGroup(String xml, String group, int h, int ts) {
        Matcher gm = Pattern.compile("<objectgroup[^>]*\\bname=\"" + group + "\"[^>]*>([\\s\\S]*?)</objectgroup>").matcher(xml);
        assertTrue(gm.find());
        Matcher om = Pattern.compile("<object[^>]*\\bname=\"([^\"]+)\"[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*\\bwidth=\"([\\d.]+)\"[^>]*\\bheight=\"([\\d.]+)\"").matcher(gm.group(1));
        Map<String, WorldPoint> res = new LinkedHashMap<>();
        while (om.find()) {
            float x = Float.parseFloat(om.group(2)), y = Float.parseFloat(om.group(3));
            float ow = Float.parseFloat(om.group(4)), oh = Float.parseFloat(om.group(5));
            res.put(om.group(1), new WorldPoint((x + ow / 2f) / ts, h - (y + oh / 2f) / ts));
        }
        return res;
    }

    private static List<HazardZone> parseHazards(String xml, int h, int ts) {
        Matcher gm = Pattern.compile("<objectgroup[^>]*\\bname=\"hazards\"[^>]*>([\\s\\S]*?)</objectgroup>").matcher(xml);
        if (!gm.find()) return List.of();
        Matcher om = Pattern.compile("<object[^>]*\\bname=\"([^\"]+)\"[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*\\bwidth=\"([\\d.]+)\"[^>]*\\bheight=\"([\\d.]+)\"").matcher(gm.group(1));
        List<HazardZone> list = new ArrayList<>();
        while (om.find()) {
            float x = Float.parseFloat(om.group(2)), y = Float.parseFloat(om.group(3));
            float ow = Float.parseFloat(om.group(4)), oh = Float.parseFloat(om.group(5));
            list.add(new HazardZone(om.group(1), x / ts, h - (y + oh) / ts, ow / ts, oh / ts));
        }
        return list;
    }

    private static int extractInt(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        assertTrue(m.find());
        return Integer.parseInt(m.group(1));
    }
}