import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Packs image-generated VFX into small, aligned pixel-art strips. No game logic lives here. */
final class CombatEffectAssets {
    static final Path OUTPUT = Path.of("assets/textures/effects");
    static final Path METADATA = Path.of("assets/data/animations/combat-effects.json");
    static final int[] SILVER = {0xfffffce8, 0xffbec2c8, 0xff606775};
    static final int[] ASH = {0xfffff5bf, 0xffffd15a, 0xffff9500, 0xff54545b, 0xff8b8b90};
    static final int[] BLUE = {0xfffffced, 0xff6bf3f7, 0xff00c6d8, 0xff2458a2};
    static final int[] IMPACT = {0xfffafafa, 0xffbcbcbc, 0xff626262};
    static final List<Effect> EFFECTS = List.of(
        new Effect("slash-basic", "Chém thường", 32, 3, 3, 40, false, 4, 16, .09,
            new double[]{220,220,220}, new double[]{364,364,364}, SILVER, 0),
        new Effect("ash-cleave", "Trảm Tro", 64, 4, 2, 50, false, 8, 32, .12,
            new double[]{180,180,180,180}, new double[]{316,316,316,316}, ASH, 36),
        new Effect("mage-bolt", "Đạn thường", 16, 2, 2, 80, true, 11, 8, 1.0/30,
            new double[]{616,615.5}, new double[]{450,450}, BLUE, 3),
        new Effect("primordial-flame", "Mũi Lửa Khởi Nguyên", 32, 3, 3, 60, true, 24, 16, 22.0/502,
            new double[]{534.3,532.4,535.2}, new double[]{364.3,364.1,364}, BLUE, 6),
        new Effect("hit-flash", "Trúng đòn", 16, 3, 3, 40, false, 8, 8, 14.0/338,
            new double[]{362,362,362}, new double[]{362,362,362}, IMPACT, 0));

    static List<Sheet> build(boolean checkOnly) throws IOException {
        List<Sheet> sheets = new ArrayList<>();
        for (Effect effect : EFFECTS) {
            Path output = OUTPUT.resolve(effect.id + ".png");
            if (!checkOnly) {
                BufferedImage source = read(Path.of("art/source/effects/" + effect.id + ".png"));
                save(pack(source, effect), output);
            }
            BufferedImage image = read(output);
            validate(image, effect);
            sheets.add(new Sheet(effect, image));
            System.out.printf("PASS %s: %dx%d, %d frames, %d colors, %d bytes%n", effect.id,
                image.getWidth(), image.getHeight(), effect.frames, effect.palette.length, Files.size(output));
        }
        if (!checkOnly) writeMetadata();
        return sheets;
    }

    private static BufferedImage pack(BufferedImage source, Effect e) {
        BufferedImage result = new BufferedImage(e.cell * e.frames, e.cell, BufferedImage.TYPE_INT_ARGB);
        int rows = e.frames / e.sourceColumns;
        for (int f = 0; f < e.frames; f++) {
            int x0 = (int)Math.round(f % e.sourceColumns * source.getWidth() / (double)e.sourceColumns);
            int x1 = (int)Math.round((f % e.sourceColumns + 1) * source.getWidth() / (double)e.sourceColumns);
            int y0 = (int)Math.round(f / e.sourceColumns * source.getHeight() / (double)rows);
            int y1 = (int)Math.round((f / e.sourceColumns + 1) * source.getHeight() / (double)rows);
            for (int y = 0; y < e.cell; y++) for (int x = 0; x < e.cell; x++) {
                // A 90-degree mask keeps Trảm Tro's visible sweep inside its specified cone.
                if (e.id.equals("ash-cleave") && (x < e.anchorX || Math.abs(y + .5 - e.anchorY) > x + .5 - e.anchorX)) continue;
                int sx = (int)Math.floor(e.sourceX[f] + (x + .5 - e.anchorX) / e.scale);
                int sy = (int)Math.floor(e.sourceY[f] + (y + .5 - e.anchorY) / e.scale);
                if (sx < 0 || sy < 0 || sx >= x1-x0 || sy >= y1-y0) continue;
                int pixel = source.getRGB(x0 + sx, y0 + sy);
                if ((pixel >>> 24) >= 192) result.setRGB(f * e.cell + x, y, nearest(pixel, e.palette));
            }
        }
        return result;
    }

    private static int nearest(int pixel, int[] palette) {
        int best = palette[0], distance = Integer.MAX_VALUE;
        for (int candidate : palette) {
            int r = (pixel >> 16 & 255) - (candidate >> 16 & 255);
            int g = (pixel >> 8 & 255) - (candidate >> 8 & 255);
            int b = (pixel & 255) - (candidate & 255);
            int score = r*r + g*g + b*b;
            if (score < distance) { best = candidate; distance = score; }
        }
        return best;
    }

    private static void validate(BufferedImage image, Effect e) {
        if (image.getWidth() != e.cell*e.frames || image.getHeight() != e.cell) throw new IllegalStateException(e.id + ": size");
        HashSet<Integer> colors = new HashSet<>();
        for (int f = 0; f < e.frames; f++) {
            int count = 0;
            double whiteX = 0, whiteY = 0; int whites = 0;
            for (int y = 0; y < e.cell; y++) for (int x = 0; x < e.cell; x++) {
                int p = image.getRGB(f*e.cell+x, y), a = p >>> 24;
                if (a == 0) { if (p != 0) throw new IllegalStateException(e.id + ": hidden RGB"); continue; }
                if (a != 255 || x == 0 || y == 0 || x == e.cell-1 || y == e.cell-1) throw new IllegalStateException(e.id + ": alpha/clipping at frame " + f);
                count++; colors.add(p);
                if (p == BLUE[0]) { whiteX += x+.5; whiteY += y+.5; whites++; }
            }
            if (count == 0) throw new IllegalStateException(e.id + ": empty frame " + f);
            if (e.loop && (whites == 0 || Math.abs(whiteX/whites-e.anchorX)>1 || Math.abs(whiteY/whites-e.anchorY)>1)) {
                throw new IllegalStateException(e.id + ": unstable projectile head " + f);
            }
        }
        if (colors.size() > e.palette.length) throw new IllegalStateException(e.id + ": palette");
    }

    private static void writeMetadata() throws IOException {
        List<String> entries = new ArrayList<>();
        for (Effect e : EFFECTS) {
            entries.add(String.format(Locale.ROOT, """
                {
                  "id": "%s", "texture": "textures/effects/%s.png",
                  "frameWidth": %d, "frameHeight": %d, "columns": %d, "rows": 1,
                  "frameDurationSeconds": %.2f, "loop": %s,
                  "anchorTopLeftPixels": { "x": %d, "y": %d },
                  "originBottomLeftPixels": { "x": %d, "y": %d },
                  "referenceRadiusPixels": %d,
                  "defaultDirection": "right", "textureFilter": "Nearest"
                }""", e.id,e.id,e.cell,e.cell,e.frames,e.ms/1000.0,e.loop,e.anchorX,e.anchorY,e.anchorX,e.cell-e.anchorY,e.referenceRadius));
        }
        String json = "{\n  \"schemaVersion\": 1,\n  \"effects\": [\n" + String.join(",\n", entries) + "\n  ],\n" + """
                  "gameplayTimingSource": "CombatSystem; VFX never applies damage",
                  "aimPreview": {
                    "ash-cleave": { "shape": "cone", "angleDegrees": 90, "radiusTiles": 2.2, "color": "#FFD15A", "fillAlpha": 0.18 },
                    "primordial-flame": { "shape": "ray", "maxLengthTiles": 9, "projectileRadiusTiles": 0.18, "color": "#6BF3F7", "clipAtFirstWall": true },
                    "unavailableColor": "#777777"
                  }
                }
                """;
        Files.createDirectories(METADATA.getParent()); Files.writeString(METADATA, json, StandardCharsets.UTF_8);
    }

    static BufferedImage read(Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) throw new IOException("Not an image: " + path); return image;
    }
    static void save(BufferedImage image, Path path) throws IOException {
        Files.createDirectories(path.getParent());
        if (!ImageIO.write(image, "png", path.toFile())) throw new IOException("PNG writer unavailable");
    }
    record Effect(String id, String name, int cell, int frames, int sourceColumns, int ms, boolean loop,
                  int anchorX, int anchorY, double scale, double[] sourceX, double[] sourceY, int[] palette, int referenceRadius) {}
    record Sheet(Effect effect, BufferedImage image) {}
}
