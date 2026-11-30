import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class ApplyPhase4Spawns {
    private record Slot(String id, float worldX, float worldY) {}

    // Khop 100% voi EntityFactory.NORMAL_ROOM_CLUSTER_SLOTS (C4.2)
    private static final List<Slot> SLOTS = List.of(
            new Slot("enemy-01", 11.5f, 11.5f),
            new Slot("enemy-02", 13.5f, 12.5f),
            new Slot("enemy-03", 15.5f, 7.5f),
            new Slot("enemy-04", 17.5f, 8.5f),
            new Slot("enemy-05", 26.5f, 13.5f),
            new Slot("enemy-06", 28.5f, 14.5f),
            new Slot("enemy-07", 13.5f, 10.5f),
            new Slot("enemy-08", 17.5f, 6.5f),
            new Slot("enemy-09", 26.5f, 15.5f)
    );

    public static void main(String[] args) throws Exception {
        updateMap(Path.of("assets/maps/normal-l-pairs.tmx"));
        updateMap(Path.of("assets/maps/normal-four-bars.tmx"));
        System.out.println("Done updating 9 enemy spawns (enemy-01..enemy-09) in both normal TMX maps.");
    }

    private static void updateMap(Path path) throws Exception {
        String xml = Files.readString(path, StandardCharsets.UTF_8);
        int heightTiles = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int tileSize = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");

        int nextObjectId = findMaxObjectId(xml) + 1;
        StringBuilder objectsXml = new StringBuilder();
        for (Slot slot : SLOTS) {
            // TiledRect center = (x + tileSize/2, y + tileSize/2); libGDX flipY=true => worldY = heightTiles - centerY/tileSize
            float tmxX = (slot.worldX() - 0.5f) * tileSize;
            float tmxY = (heightTiles - slot.worldY() - 0.5f) * tileSize;
            objectsXml.append(String.format(Locale.ROOT,
                    "  <object id=\"%d\" name=\"%s\" x=\"%.1f\" y=\"%.1f\" width=\"%d\" height=\"%d\"/>\n",
                    nextObjectId++, slot.id(), tmxX, tmxY, tileSize, tileSize));
        }

        Pattern groupPattern = Pattern.compile(
                "(<objectgroup[^>]*\\bname=\"enemy_spawns\"[^>]*>)([\\s\\S]*?)(</objectgroup>)");
        Matcher m = groupPattern.matcher(xml);
        if (!m.find()) {
            throw new IllegalStateException("Missing objectgroup 'enemy_spawns' in " + path);
        }
        String updated = m.replaceFirst("$1\n" + Matcher.quoteReplacement(objectsXml.toString()) + " $3");
        Files.writeString(path, updated, StandardCharsets.UTF_8);
        System.out.println("Updated: " + path);
    }

    private static int extractInt(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        if (!m.find()) throw new IllegalStateException("Missing attribute: " + regex);
        return Integer.parseInt(m.group(1));
    }

    private static int findMaxObjectId(String xml) {
        Matcher m = Pattern.compile("<object[^>]*\\bid=\"(\\d+)\"").matcher(xml);
        int max = 100;
        while (m.find()) {
            max = Math.max(max, Integer.parseInt(m.group(1)));
        }
        return max;
    }
}