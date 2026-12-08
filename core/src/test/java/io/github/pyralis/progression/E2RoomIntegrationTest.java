package io.github.pyralis.progression;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.combat.DamageResult;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.world.*;
import java.util.HashMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;

class E2RoomIntegrationTest {
    private CampaignSession campaign() {
        CampaignSession campaign = new CampaignSession(new ProfileDto());
        campaign.startNewCampaign("fighter", "chapter_1", "c1_r1", "sword_bronze", new VitalsDto(120, 40, 100));
        return campaign;
    }
    private CollisionNavigationAdapter navigation(RoomTemplate template) {
        boolean[][] walls = new boolean[template.width()][template.height()];
        template.walls().forEach(cell -> walls[cell.x()][cell.y()] = true);
        return new CollisionNavigationAdapter(new GridCollisionWorld(template.width(), template.height(), walls), template.width(), template.height());
    }
    private RoomPlaySession scene(CampaignSession campaign, VitalsDto entry) {
        var definition = RoomCatalog.room(campaign.getCurrentRoomId());
        String templateId = definition.mapPath().replace("maps/", "").replace(".tmx", "");
        RoomTemplate template = RoomTemplates.byId(templateId);
        boolean[][] walls = new boolean[template.width()][template.height()];
        template.walls().forEach(cell -> walls[cell.x()][cell.y()] = true);
        var spawns = new HashMap<String, WorldPoint>();
        for (int i = 0; i < template.enemies().size(); i++) spawns.put("enemy-0" + (i + 1), template.enemies().get(i));
        return new RoomPlaySession(campaign, definition, new RoomGeometry(
                new GridCollisionWorld(template.width(), template.height(), walls), template.player(), spawns, template.portal()), entry);
    }
    @Test void mapsKeepOuterBoundaryAndTwoTileMainRoute() {
        for (RoomTemplate template : RoomTemplates.all()) {
            var map = navigation(template);
            for (int x = 0; x < template.width(); x++) { assertTrue(map.isTileBlocked(x, 0)); assertTrue(map.isTileBlocked(x, template.height() - 1)); }
            for (int y = 0; y < template.height(); y++) { assertTrue(map.isTileBlocked(0, y)); assertTrue(map.isTileBlocked(template.width() - 1, y)); }
            var player = new Vector2(template.player().x(), template.player().y());
            var portal = new Vector2(template.portal().x(), template.portal().y());
            assertFalse(PathfindingBFS.findPath(player, portal, 1.8f, map).isEmpty(), template.id());
            for (WorldPoint enemy : template.enemies()) {
                assertFalse(PathfindingBFS.findPath(player, new Vector2(enemy.x(), enemy.y()), 0.6f, map).isEmpty(), template.id());
            }
            if (template.id().equals("boss-open")) {
                for (int x = 1; x < template.width() - 1; x++) for (int y = 1; y < template.height() - 1; y++) assertFalse(map.isTileBlocked(x, y));
                assertTrue(map.canFitAt(template.enemies().getFirst().x(), template.enemies().getFirst().y(), 1.2f));
            }
        }
    }
    @Test void generatedTmxWallsMatchAuthoringSource() throws Exception {
        var factory = DocumentBuilderFactory.newInstance(); factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        for (RoomTemplate template : RoomTemplates.all()) {
            var doc = factory.newDocumentBuilder().parse(GameAssetDirectory.locate().resolve("maps/" + template.id() + ".tmx").toFile());
            assertEquals("32", doc.getDocumentElement().getAttribute("tilewidth"));
            var layers = doc.getElementsByTagName("layer"); String[] gids = null;
            for (int i = 0; i < layers.getLength(); i++) {
                var layer = (org.w3c.dom.Element) layers.item(i);
                if (layer.getAttribute("name").equals("walls")) gids = layer.getTextContent().trim().split("\\s*,\\s*");
            }
            assertNotNull(gids); assertEquals(template.width() * template.height(), gids.length);
            for (int y = 0; y < template.height(); y++) for (int x = 0; x < template.width(); x++)
                assertEquals(template.wall(x, y), Integer.parseInt(gids[(template.height() - 1 - y) * template.width() + x].trim()) != 0);
        }
    }
    @Test void catalogSpawnsCurrentClusterRosterAndExactlyOneBossForEachChapter() {
        int[][] expectedCounts = {{7,7,8,1},{7,8,8,1},{8,8,9,1}};
        for (int chapter = 1; chapter <= 3; chapter++) for (int index = 1; index <= 4; index++) {
            var definition = RoomCatalog.room("c" + chapter + "_r" + index); definition.validate();
            assertEquals(expectedCounts[chapter-1][index-1], definition.enemies().size(), definition.id());
            assertTrue(java.nio.file.Files.exists(GameAssetDirectory.locate().resolve(definition.mapPath())));
        }
    }
    @Test void clearOpensOnePooledPortalAndSecondRoomUnlocksShopWithoutRefillingPlayer() {
        CampaignSession campaign = campaign();
        try (var first = scene(campaign, new VitalsDto(70, 10, 50))) {
            first.tick(1, Vector2.Zero); first.enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(9999)));
            first.tick(0, Vector2.Zero); first.tick(0, Vector2.Zero);
            assertEquals(RoomState.PORTAL_READY, first.room().getState()); assertFalse(campaign.isShopUnlocked());
            assertEquals(1, first.portals().getDebugStats().created());
            var context = first.portals().confirmTransition(campaign.getCampaignId(), false, campaign.isShopUnlocked());
            campaign.advanceToDestination(context, null);
            try (var second = scene(campaign, first.currentVitals())) {
                assertEquals(70, second.player().getVitals().getHp());
                assertEquals(10, second.player().getVitals().getMana());
                second.tick(1, Vector2.Zero); second.enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(9999)));
                second.tick(0, Vector2.Zero); assertTrue(campaign.isShopUnlocked());
                campaign.retryChapter(); assertFalse(campaign.isShopUnlocked()); assertEquals(0, campaign.getGold());
                assertEquals("c1_r1", campaign.getCurrentRoomId());
            }
        }
    }
    @Test void simultaneousPlayerAndEnemyDeathNeverGrantsClearRewardsOrPortal() {
        CampaignSession campaign = campaign();
        try (var scene = scene(campaign, null)) {
            scene.tick(1, Vector2.Zero); float before = scene.simulationTime();
            scene.enemies().forEach(enemy -> enemy.receiveDamage(new DamageResult(9999)));
            scene.player().receiveDamage(new DamageResult(9999)); scene.tick(1, new Vector2(1, 0));
            assertEquals(RoomState.FAILED, scene.room().getState()); assertEquals(before, scene.simulationTime());
            assertEquals(0, campaign.getGold()); assertNull(scene.portals().getActivePortalHandle());
        }
    }
}
