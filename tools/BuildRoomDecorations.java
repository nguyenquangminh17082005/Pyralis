import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

public class BuildRoomDecorations {
    private static final int TILE = 32;
    private static final int COLS = 8;
    private static final int ROWS = 3;

    public static void main(String[] args) throws Exception {
        Path tilesetPath = Path.of("assets/textures/rooms/decorations.png");
        Path previewPath = Path.of("art/source/e33-decoration-preview.png");
        Files.createDirectories(tilesetPath.getParent());
        Files.createDirectories(previewPath.getParent());

        BufferedImage sheet = new BufferedImage(COLS * TILE, ROWS * TILE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        // Hang 0 (Chuong 1 - Cong Tro): da nut, tro tan, gach vo, vet chay
        drawCrack(g, 0, 0, new Color(28, 26, 32, 180));
        drawAshPile(g, 1, 0, new Color(72, 68, 76, 170), new Color(110, 82, 64, 150));
        drawRubble(g, 2, 0, new Color(66, 62, 72, 190), new Color(42, 40, 48, 200));
        drawScorch(g, 3, 0, new Color(22, 18, 24, 150), new Color(95, 52, 32, 90));
        drawPebbles(g, 4, 0, new Color(80, 76, 86, 175));
        drawBrokenBrick(g, 5, 0, new Color(74, 68, 78, 185), new Color(36, 34, 42, 195));
        drawEmberDust(g, 6, 0, new Color(64, 58, 66, 150), new Color(138, 74, 42, 130));
        drawCornerMoss(g, 7, 0, new Color(58, 66, 62, 145));

        // Hang 1 (Chuong 2 - Ham Giam Hon): an co mo, xich gi, nen tat, gach ran tim
        drawCrack(g, 0, 1, new Color(30, 24, 44, 185));
        drawRuneMark(g, 1, 1, new Color(84, 70, 128, 135));
        drawChainScrap(g, 2, 1, new Color(78, 82, 94, 185), new Color(40, 42, 52, 195));
        drawCandleStub(g, 3, 1, new Color(112, 106, 98, 185), new Color(62, 54, 72, 170));
        drawPebbles(g, 4, 1, new Color(74, 66, 96, 170));
        drawBrokenBrick(g, 5, 1, new Color(66, 58, 88, 185), new Color(34, 28, 48, 195));
        drawSoulDust(g, 6, 1, new Color(72, 64, 108, 140), new Color(102, 128, 150, 120));
        drawCornerMoss(g, 7, 1, new Color(52, 54, 82, 150));

        // Hang 2 (Chuong 3 - Dien Vua Cu): gach hoang gia vo, tro vang, tham rach, an vang mo
        drawCrack(g, 0, 2, new Color(36, 28, 24, 185));
        drawRuneMark(g, 1, 2, new Color(132, 104, 56, 135));
        drawRubble(g, 2, 2, new Color(88, 76, 64, 185), new Color(52, 44, 38, 195));
        drawTornCarpet(g, 3, 2, new Color(92, 38, 44, 155), new Color(134, 106, 54, 150));
        drawPebbles(g, 4, 2, new Color(96, 84, 68, 175));
        drawBrokenBrick(g, 5, 2, new Color(86, 74, 62, 185), new Color(46, 38, 32, 195));
        drawEmberDust(g, 6, 2, new Color(76, 66, 56, 150), new Color(156, 120, 56, 135));
        drawCornerMoss(g, 7, 2, new Color(82, 68, 48, 145));

        g.dispose();
        ImageIO.write(sheet, "png", tilesetPath.toFile());

        // Tao anh bo cuc mau (E3.3 preview) tren nen san toi 12x6 tile
        BufferedImage preview = new BufferedImage(12 * TILE, 6 * TILE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = preview.createGraphics();
        pg.setColor(new Color(38, 36, 44));
        pg.fillRect(0, 0, preview.getWidth(), preview.getHeight());
        pg.setColor(new Color(46, 44, 54));
        for (int x = 0; x < 12; x++) {
            for (int y = 0; y < 6; y++) {
                pg.drawRect(x * TILE, y * TILE, TILE - 1, TILE - 1);
            }
        }
        int[][] sample = {
            {0, 1, 2, 3, 4, 5, 6, 7},
            {0, 1, 2, 3, 4, 5, 6, 7},
            {0, 1, 2, 3, 4, 5, 6, 7}
        };
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int sx = sample[row][col] * TILE;
                int sy = row * TILE;
                int dx = (col + 2) * TILE;
                int dy = (row * 2) * TILE;
                pg.drawImage(sheet, dx, dy, dx + TILE, dy + TILE, sx, sy, sx + TILE, sy + TILE, null);
            }
        }
        pg.dispose();
        ImageIO.write(preview, "png", previewPath.toFile());
        System.out.println("Generated: " + tilesetPath + " and " + previewPath);
    }

    private static void drawCrack(Graphics2D g, int col, int row, Color c) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(c);
        g.fillRect(ox + 6, oy + 10, 6, 2);
        g.fillRect(ox + 12, oy + 12, 5, 2);
        g.fillRect(ox + 16, oy + 14, 6, 2);
        g.fillRect(ox + 14, oy + 16, 2, 6);
        g.fillRect(ox + 16, oy + 22, 4, 2);
    }

    private static void drawAshPile(Graphics2D g, int col, int row, Color ash, Color ember) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(ash);
        g.fillRect(ox + 8, oy + 18, 16, 6);
        g.fillRect(ox + 11, oy + 15, 10, 4);
        g.setColor(ember);
        g.fillRect(ox + 14, oy + 19, 2, 2);
        g.fillRect(ox + 19, oy + 21, 2, 2);
    }

    private static void drawRubble(Graphics2D g, int col, int row, Color light, Color dark) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(dark);
        g.fillRect(ox + 7, oy + 18, 8, 6);
        g.fillRect(ox + 17, oy + 20, 6, 5);
        g.setColor(light);
        g.fillRect(ox + 8, oy + 17, 6, 4);
        g.fillRect(ox + 18, oy + 19, 4, 3);
    }

    private static void drawScorch(Graphics2D g, int col, int row, Color outer, Color inner) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(outer);
        g.fillOval(ox + 6, oy + 8, 20, 16);
        g.setColor(inner);
        g.fillOval(ox + 11, oy + 12, 10, 8);
    }

    private static void drawPebbles(Graphics2D g, int col, int row, Color c) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(c);
        g.fillRect(ox + 7, oy + 9, 3, 2);
        g.fillRect(ox + 21, oy + 13, 3, 3);
        g.fillRect(ox + 12, oy + 22, 4, 2);
        g.fillRect(ox + 23, oy + 24, 2, 2);
    }

    private static void drawBrokenBrick(Graphics2D g, int col, int row, Color top, Color edge) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(edge);
        g.fillRect(ox + 8, oy + 12, 15, 9);
        g.setColor(top);
        g.fillRect(ox + 9, oy + 12, 13, 6);
        g.setColor(edge);
        g.fillRect(ox + 15, oy + 12, 2, 6);
    }

    private static void drawEmberDust(Graphics2D g, int col, int row, Color dust, Color spark) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(dust);
        g.fillRect(ox + 6, oy + 14, 18, 4);
        g.fillRect(ox + 10, oy + 18, 12, 4);
        g.setColor(spark);
        g.fillRect(ox + 9, oy + 15, 2, 2);
        g.fillRect(ox + 18, oy + 19, 2, 2);
        g.fillRect(ox + 14, oy + 16, 2, 2);
    }

    private static void drawSoulDust(Graphics2D g, int col, int row, Color dust, Color glow) {
        drawEmberDust(g, col, row, dust, glow);
    }

    private static void drawCornerMoss(Graphics2D g, int col, int row, Color c) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(c);
        g.fillRect(ox + 2, oy + 2, 10, 4);
        g.fillRect(ox + 2, oy + 6, 6, 5);
        g.fillRect(ox + 4, oy + 11, 3, 3);
    }

    private static void drawRuneMark(Graphics2D g, int col, int row, Color c) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(c);
        g.drawOval(ox + 7, oy + 7, 18, 18);
        g.drawLine(ox + 16, oy + 9, ox + 16, oy + 23);
        g.drawLine(ox + 10, oy + 16, ox + 22, oy + 16);
    }

    private static void drawChainScrap(Graphics2D g, int col, int row, Color metal, Color shadow) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(shadow);
        g.fillRect(ox + 7, oy + 15, 18, 4);
        g.setColor(metal);
        g.drawRect(ox + 7, oy + 13, 6, 4);
        g.drawRect(ox + 12, oy + 14, 6, 4);
        g.drawRect(ox + 17, oy + 13, 6, 4);
    }

    private static void drawCandleStub(Graphics2D g, int col, int row, Color wax, Color base) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(base);
        g.fillRect(ox + 11, oy + 21, 10, 4);
        g.setColor(wax);
        g.fillRect(ox + 14, oy + 14, 4, 8);
        g.setColor(base);
        g.fillRect(ox + 15, oy + 12, 2, 2);
    }

    private static void drawTornCarpet(Graphics2D g, int col, int row, Color cloth, Color trim) {
        int ox = col * TILE, oy = row * TILE;
        g.setColor(cloth);
        g.fillRect(ox + 6, oy + 8, 20, 14);
        g.setColor(trim);
        g.fillRect(ox + 6, oy + 8, 20, 2);
        g.fillRect(ox + 6, oy + 20, 14, 2);
    }
}