import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class ApplyRoomDecorations {
    private static final String TILESET_TAG =
            "<tileset firstgid=\"25\" name=\"decorations\" tilewidth=\"32\" tileheight=\"32\" tilecount=\"24\" columns=\"8\">"
            + "<image source=\"../textures/rooms/decorations.png\" width=\"256\" height=\"96\"/></tileset>";

    // GID 25..31: da nut, tro tan, gach vo, vet chay, soi, gach ran, bui than (hang 0 cua decorations.png)
    private static final int[] NORMAL_DECOR_GIDS = {25, 26, 27, 29, 30, 31};
    // Boss room: chi dung chi tiet nhe quanh vien (da nut, soi, gach ran, bui than)
    private static final int[] BOSS_DECOR_GIDS = {25, 29, 30, 31};

    public static void main(String[] args) throws Exception {
        applyToMap(Path.of("assets/maps/normal-l-pairs.tmx"), false, 101);
        applyToMap(Path.of("assets/maps/normal-four-bars.tmx"), false, 202);
        applyToMap(Path.of("assets/maps/boss-open.tmx"), true, 303);
        System.out.println("Done applying decorations to all 3 TMX maps.");
    }

    private static void applyToMap(Path path, boolean bossRoom, int seed) throws Exception {
        String xml = Files.readString(path, StandardCharsets.UTF_8);

        int width = extractAttr(xml, "<map[^>]*\\bwidth=\"(\\d+)\"");
        int height = extractAttr(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int tileSize = extractAttr(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");

        // 1. Chen tileset decorations neu chua co
        if (!xml.contains("name=\"decorations\"")) {
            xml = xml.replaceFirst("(</tileset>)", "$1\n" + Matcher.quoteReplacement(TILESET_TAG));
        }

        // 2. Doc layer walls
        int[][] walls = parseCsvLayer(xml, "walls", width, height);

        // 3. Danh dau cac o cam (tuong + khu vuc spawn/portal)
        boolean[][] forbidden = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (walls[y][x] != 0) forbidden[y][x] = true;
            }
        }

        Matcher objMatcher = Pattern.compile("<object[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*/?>").matcher(xml);
        while (objMatcher.find()) {
            int tx = (int) Math.floor(Double.parseDouble(objMatcher.group(1)) / tileSize);
            int ty = (int) Math.floor(Double.parseDouble(objMatcher.group(2)) / tileSize);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = tx + dx, ny = ty + dy;
                    if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                        forbidden[ny][nx] = true;
                    }
                }
            }
        }

        // 4. Dien layer decoration co dinh theo seed (khong random moi lan chay)
        int[][] decor = new int[height][width];
        int[] palette = bossRoom ? BOSS_DECOR_GIDS : NORMAL_DECOR_GIDS;
        Random rng = new Random(seed);

        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                if (forbidden[y][x]) continue;

                if (bossRoom) {
                    boolean nearBorder = x <= 3 || x >= width - 4 || y <= 2 || y >= height - 3;
                    if (!nearBorder) continue;
                }

                // Khong dat 2 o trang tri dinh sat nhau de san thoang va de nhin dan/telegraph
                if (decor[y - 1][x] != 0 || decor[y][x - 1] != 0 || decor[y - 1][x - 1] != 0) continue;

                boolean nearWall = walls[y - 1][x] != 0 || walls[y + 1][x] != 0
                        || walls[y][x - 1] != 0 || walls[y][x + 1] != 0;
                double chance = bossRoom ? 0.14 : (nearWall ? 0.18 : 0.06);

                if (rng.nextDouble() < chance) {
                    decor[y][x] = palette[rng.nextInt(palette.length)];
                }
            }
        }

        // 5. Ghi de CSV vao <layer name="decoration">
        String csv = toCsv(decor, width, height);
        Pattern decorPattern = Pattern.compile(
                "(<layer\\s+name=\"decoration\"[^>]*>\\s*<data\\s+encoding=\"csv\">)([\\s\\S]*?)(</data>\\s*</layer>)");
        Matcher m = decorPattern.matcher(xml);
        if (!m.find()) {
            throw new IllegalStateException("Missing decoration layer in " + path);
        }
        String updated = m.replaceFirst("$1\n" + csv + "\n$3");
        Files.writeString(path, updated, StandardCharsets.UTF_8);
        System.out.println("Updated: " + path);
    }

    private static int extractAttr(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        if (!m.find()) throw new IllegalStateException("Missing attribute: " + regex);
        return Integer.parseInt(m.group(1));
    }

    private static int[][] parseCsvLayer(String xml, String layerName, int width, int height) {
        Pattern p = Pattern.compile(
                "<layer\\s+name=\"" + layerName + "\"[^>]*>\\s*<data\\s+encoding=\"csv\">([\\s\\S]*?)</data>");
        Matcher m = p.matcher(xml);
        if (!m.find()) throw new IllegalStateException("Missing layer: " + layerName);
        String[] tokens = m.group(1).trim().split("[,\\s]+");
        int[][] grid = new int[height][width];
        for (int i = 0; i < width * height; i++) {
            grid[i / width][i % width] = Integer.parseInt(tokens[i]);
        }
        return grid;
    }

    private static String toCsv(int[][] grid, int width, int height) {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sb.append(grid[y][x]);
                if (x < width - 1 || y < height - 1) sb.append(',');
            }
            if (y < height - 1) sb.append('\n');
        }
        return sb.toString();
    }
}