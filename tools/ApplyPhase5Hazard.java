import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class ApplyPhase5Hazard {
    public static void main(String[] args) throws Exception {
        Path path = Path.of("assets/maps/normal-four-bars.tmx");
        String xml = Files.readString(path, StandardCharsets.UTF_8);

        int width = extractInt(xml, "<map[^>]*\\bwidth=\"(\\d+)\"");
        int height = extractInt(xml, "<map[^>]*\\bheight=\"(\\d+)\"");
        int tileSize = extractInt(xml, "<map[^>]*\\btilewidth=\"(\\d+)\"");

        boolean[][] solid = parseWalls(xml, width, height);
        float[] player = parseSingle(xml, "player_spawn", height, tileSize);
        float[] portal = parseSingle(xml, "portal_spawn", height, tileSize);
        List<float[]> enemies = parseAll(xml, "enemy_spawns", height, tileSize);

        // Tìm vùng 4x4 nằm gần tâm phòng nhất, không đụng tường/spawn và không chặn đường player -> portal
        int bestX = -1, bestY = -1;
        double bestDist = Double.MAX_VALUE;
        for (int x = 1; x <= width - 5; x++) {
            for (int y = 1; y <= height - 5; y++) {
                if (!isAreaClear(x, y, 4, 4, solid, player, portal, enemies)) continue;
                if (!hasPathAvoiding(width, height, solid, x, y, 4, 4,
                        (int) player[0], (int) player[1], (int) portal[0], (int) portal[1])) continue;
                double cx = x + 2.0, cy = y + 2.0;
                double dist = Math.hypot(cx - width / 2.0, cy - height / 2.0);
                if (dist < bestDist) {
                    bestDist = dist;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        if (bestX < 0) throw new IllegalStateException("No valid 4x4 hazard zone found in " + path);

        int nextId = findMaxObjectId(xml) + 1;
        float tmxX = bestX * tileSize;
        float tmxY = (height - (bestY + 4)) * tileSize;
        String groupXml = String.format(Locale.ROOT,
                " <objectgroup name=\"hazards\">\n"
                + "  <object id=\"%d\" name=\"hazard-01\" x=\"%.1f\" y=\"%.1f\" width=\"%d\" height=\"%d\"/>\n"
                + " </objectgroup>\n",
                nextId, tmxX, tmxY, 4 * tileSize, 4 * tileSize);

        String cleaned = xml.replaceAll("(?s)\\s*<objectgroup[^>]*\\bname=\"hazards\"[^>]*>.*?</objectgroup>\\s*", "\n");
        String updated = cleaned.replace("</map>", groupXml + "</map>");
        Files.writeString(path, updated, StandardCharsets.UTF_8);

        System.out.printf(Locale.ROOT, "Placed 4x4 hazard-01 at world=(%d..%d, %d..%d) in %s%n",
                bestX, bestX + 4, bestY, bestY + 4, path);
    }

    private static boolean isAreaClear(int x0, int y0, int w, int h, boolean[][] solid,
                                       float[] player, float[] portal, List<float[]> enemies) {
        for (int x = x0; x < x0 + w; x++)
            for (int y = y0; y < y0 + h; y++)
                if (solid[x][y]) return false;
        if (overlaps(x0, y0, w, h, player, 1.0f)) return false;
        if (overlaps(x0, y0, w, h, portal, 1.0f)) return false;
        for (float[] e : enemies)
            if (overlaps(x0, y0, w, h, e, 0.5f)) return false;
        return true;
    }

    private static boolean overlaps(int x0, int y0, int w, int h, float[] pt, float pad) {
        return pt[0] >= x0 - pad && pt[0] <= x0 + w + pad && pt[1] >= y0 - pad && pt[1] <= y0 + h + pad;
    }

    private static boolean hasPathAvoiding(int w, int h, boolean[][] solid, int hx, int hy, int hw, int hh,
                                           int sx, int sy, int gx, int gy) {
        boolean[][] vis = new boolean[w][h];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sy});
        vis[sx][sy] = true;
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (c[0] == gx && c[1] == gy) return true;
            for (int[] d : dirs) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || vis[nx][ny] || solid[nx][ny]) continue;
                if (nx >= hx && nx < hx + hw && ny >= hy && ny < hy + hh) continue;
                vis[nx][ny] = true;
                q.add(new int[]{nx, ny});
            }
        }
        return false;
    }

    private static boolean[][] parseWalls(String xml, int w, int h) {
        Matcher m = Pattern.compile("<layer\\s+name=\"walls\"[^>]*>\\s*<data\\s+encoding=\"csv\">([\\s\\S]*?)</data>").matcher(xml);
        if (!m.find()) throw new IllegalStateException("Missing walls layer");
        String[] tok = m.group(1).trim().split("[,\\s]+");
        boolean[][] solid = new boolean[w][h];
        for (int i = 0; i < w * h; i++) solid[i % w][h - 1 - (i / w)] = Integer.parseInt(tok[i]) != 0;
        return solid;
    }

    private static float[] parseSingle(String xml, String group, int h, int ts) {
        return parseAll(xml, group, h, ts).get(0);
    }

    private static List<float[]> parseAll(String xml, String group, int h, int ts) {
        Matcher gm = Pattern.compile("<objectgroup[^>]*\\bname=\"" + group + "\"[^>]*>([\\s\\S]*?)</objectgroup>").matcher(xml);
        if (!gm.find()) throw new IllegalStateException("Missing group: " + group);
        Matcher om = Pattern.compile("<object[^>]*\\bx=\"([\\d.]+)\"[^>]*\\by=\"([\\d.]+)\"[^>]*\\bwidth=\"([\\d.]+)\"[^>]*\\bheight=\"([\\d.]+)\"").matcher(gm.group(1));
        List<float[]> list = new ArrayList<>();
        while (om.find()) {
            float x = Float.parseFloat(om.group(1)), y = Float.parseFloat(om.group(2));
            float ow = Float.parseFloat(om.group(3)), oh = Float.parseFloat(om.group(4));
            list.add(new float[]{(x + ow / 2f) / ts, h - (y + oh / 2f) / ts});
        }
        return list;
    }

    private static int extractInt(String xml, String regex) {
        Matcher m = Pattern.compile(regex).matcher(xml);
        if (!m.find()) throw new IllegalStateException("Missing " + regex);
        return Integer.parseInt(m.group(1));
    }

    private static int findMaxObjectId(String xml) {
        Matcher m = Pattern.compile("<object[^>]*\\bid=\"(\\d+)\"").matcher(xml);
        int max = 100;
        while (m.find()) max = Math.max(max, Integer.parseInt(m.group(1)));
        return max;
    }
}