import io.github.pyralis.world.RoomTemplate;
import io.github.pyralis.world.RoomTemplates;
import io.github.pyralis.world.WorldPoint;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/** Original code-authored 32px pixel tiles, TMX layouts and a Soul icon. No input artwork is edited. */
public final class BuildRoomTiles {
    private static final int TILE = 32;
    public static void main(String[] args) throws Exception {
        Files.createDirectories(Path.of("assets/textures/rooms"));
        Files.createDirectories(Path.of("art/previews/rooms"));
        BufferedImage tiles = new BufferedImage(256, 96, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 19; i++) {
            Graphics2D g = tiles.createGraphics();
            g.translate((i % 8) * TILE, (i / 8) * TILE);
            floor(g, i % 3);
            if (i >= 3) wall(g, i - 3);
            g.dispose();
        }
        ImageIO.write(tiles, "png", Path.of("assets/textures/rooms/ash-stone.png").toFile());
        for (RoomTemplate room : RoomTemplates.all()) {
            writeMap(room);
            preview(room, tiles);
        }
        soulIcon();
        System.out.println("Generated 19 original 32px tiles, 3 TMX rooms, layout previews and Soul icon.");
    }
    private static void floor(Graphics2D g, int variation) {
        g.setColor(new Color(35 + variation * 2, 41 + variation * 2, 47 + variation * 2));
        g.fillRect(0, 0, 32, 32);
        g.setColor(new Color(29, 34, 40));
        g.drawRect(0, 0, 31, 31);
        g.setColor(new Color(48, 54, 59));
        g.drawLine(2, 2, 29, 2);
        Random random = new Random(1701 + variation);
        for (int i = 0; i < 6; i++) {
            g.setColor(i % 2 == 0 ? new Color(42, 48, 53) : new Color(30, 36, 42));
            g.fillRect(3 + random.nextInt(25), 4 + random.nextInt(24), 2 + random.nextInt(3), 1);
        }
    }
    private static void wall(Graphics2D g, int mask) {
        g.setColor(new Color(70, 78, 89)); g.fillRect(0, 0, 32, 32);
        g.setColor(new Color(53, 60, 71)); g.fillRect(1, 14, 30, 3);
        g.fillRect(14, 1, 2, 13); g.fillRect(7, 17, 2, 14);
        g.setColor(new Color(85, 94, 105)); g.drawLine(2, 3, 29, 3); g.drawLine(2, 18, 28, 18);
        if ((mask & 1) == 0) { g.setColor(new Color(115, 124, 135)); g.fillRect(0, 0, 32, 3); }
        if ((mask & 2) == 0) { g.setColor(new Color(30, 35, 43)); g.fillRect(29, 0, 3, 32); }
        if ((mask & 4) == 0) { g.setColor(new Color(24, 29, 36)); g.fillRect(0, 28, 32, 4); }
        if ((mask & 8) == 0) { g.setColor(new Color(94, 104, 116)); g.fillRect(0, 0, 2, 32); }
    }
    private static int wallTile(RoomTemplate room, int x, int y) {
        int mask = (room.wall(x, y + 1) ? 1 : 0) | (room.wall(x + 1, y) ? 2 : 0)
                | (room.wall(x, y - 1) ? 4 : 0) | (room.wall(x - 1, y) ? 8 : 0);
        return 3 + mask;
    }
    private static int floorTile(int x, int y) { return Math.floorMod(x * 13 + y * 7, 3); }
    private static void writeMap(RoomTemplate room) throws Exception {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<map version=\"1.10\" tiledversion=\"1.11.2\" orientation=\"orthogonal\" renderorder=\"right-down\" width=\"")
                .append(room.width()).append("\" height=\"").append(room.height())
                .append("\" tilewidth=\"32\" tileheight=\"32\" infinite=\"0\">\n")
                .append("<tileset firstgid=\"1\" name=\"ash-stone\" tilewidth=\"32\" tileheight=\"32\" tilecount=\"24\" columns=\"8\"><image source=\"../textures/rooms/ash-stone.png\" width=\"256\" height=\"96\"/></tileset>\n");
        for (String layer : new String[]{"ground", "walls", "decoration"}) {
            xml.append("<layer name=\"").append(layer).append("\" width=\"").append(room.width())
                    .append("\" height=\"").append(room.height()).append("\"><data encoding=\"csv\">\n");
            for (int y = room.height() - 1; y >= 0; y--) for (int x = 0; x < room.width(); x++) {
                int gid = layer.equals("ground") ? floorTile(x, y) + 1
                        : layer.equals("walls") && room.wall(x, y) ? wallTile(room, x, y) + 1 : 0;
                xml.append(gid);
                if (x != room.width() - 1 || y != 0) xml.append(',');
                if (x == room.width() - 1) xml.append('\n');
            }
            xml.append("</data></layer>\n");
        }
        xml.append("<objectgroup name=\"player_spawn\">");
        spawn(xml, room, 1, "player-start", room.player()); xml.append("</objectgroup>\n<objectgroup name=\"enemy_spawns\">");
        for (int i = 0; i < room.enemies().size(); i++) spawn(xml, room, i + 2, "enemy-0" + (i + 1), room.enemies().get(i));
        xml.append("</objectgroup>\n<objectgroup name=\"portal_spawn\">");
        spawn(xml, room, 20, "portal", room.portal());
        xml.append("</objectgroup>\n</map>\n");
        Files.writeString(Path.of("assets/maps/" + room.id() + ".tmx"), xml, StandardCharsets.UTF_8);
    }
    private static void spawn(StringBuilder xml, RoomTemplate room, int id, String name, WorldPoint point) {
        xml.append("<object id=\"").append(id).append("\" name=\"").append(name).append("\" x=\"")
                .append(Math.round(point.x() * 32 - 8)).append("\" y=\"")
                .append(Math.round((room.height() - point.y()) * 32 - 8)).append("\" width=\"16\" height=\"16\"/>\n");
    }
    private static void preview(RoomTemplate room, BufferedImage tiles) throws Exception {
        BufferedImage image = new BufferedImage(room.width() * TILE, room.height() * TILE + 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics(); g.setColor(new Color(15, 18, 24)); g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16)); g.setColor(new Color(238, 202, 103));
        g.drawString(room.id() + " | 32px tile | green=start, red=enemy, purple=portal", 12, 26);
        for (int y = 0; y < room.height(); y++) for (int x = 0; x < room.width(); x++) {
            int tile = room.wall(x, y) ? wallTile(room, x, y) : floorTile(x, y);
            int sx = tile % 8 * 32, sy = tile / 8 * 32, dy = (room.height() - 1 - y) * 32 + 40;
            g.drawImage(tiles, x * 32, dy, x * 32 + 32, dy + 32, sx, sy, sx + 32, sy + 32, null);
        }
        dot(g, room, room.player(), new Color(82, 222, 168));
        for (WorldPoint point : room.enemies()) dot(g, room, point, new Color(231, 96, 81));
        dot(g, room, room.portal(), new Color(173, 125, 246));
        g.dispose(); ImageIO.write(image, "png", Path.of("art/previews/rooms/" + room.id() + ".png").toFile());
    }
    private static void dot(Graphics2D g, RoomTemplate room, WorldPoint point, Color color) {
        g.setColor(color); g.fillOval(Math.round(point.x() * 32) - 8, Math.round((room.height() - point.y()) * 32) + 32, 16, 16);
    }
    private static void soulIcon() throws Exception {
        BufferedImage icon = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        int[] xs = {15, 20, 20, 25, 25, 23, 23, 18, 18, 10, 10, 6, 6, 9, 9, 13, 13};
        int[] ys = {2, 7, 11, 11, 23, 23, 27, 27, 30, 30, 27, 27, 17, 17, 11, 11, 6};
        g.setColor(new Color(13, 31, 43)); g.fillPolygon(xs, ys, xs.length);
        g.setColor(new Color(61, 179, 185)); g.fillRect(10, 13, 13, 11); g.fillRect(13, 8, 6, 17);
        g.setColor(new Color(135, 238, 224)); g.fillRect(13, 14, 7, 9); g.fillRect(16, 10, 3, 6);
        g.setColor(new Color(228, 255, 240)); g.fillRect(15, 17, 3, 4);
        g.dispose(); ImageIO.write(icon, "png", Path.of("assets/ui/icons/soul.png").toFile());
    }
}
