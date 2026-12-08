import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/** Run from the repo root with Java 21+: java tools/NormalizeCharacterSprites.java [--check] */
public final class NormalizeCharacterSprites {
    private static final int CELL = 64, ANCHOR_X = 32, BASELINE_Y = 60;
    private static final Path TEXTURES = Path.of("assets/textures/characters");
    private static final Path DATA = Path.of("assets/data/animations");
    private static final Path PREVIEWS = Path.of("art/previews");
    private static final List<CharacterSpec> CHARACTERS = List.of(
            new CharacterSpec("fighter", "Đấu sĩ", new double[]{248,264,264,260,252,224,232,204}, 50),
            new CharacterSpec("mage", "Pháp sư", new double[]{200,200,200,200,202,196,160,156}, 60));

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && !args[0].equals("--check")) {
            throw new IllegalArgumentException("Usage: java tools/NormalizeCharacterSprites.java [--check]");
        }
        boolean checkOnly = args.length == 1;
        List<BufferedImage> sheets = new ArrayList<>();
        for (CharacterSpec spec : CHARACTERS) {
            Path output = TEXTURES.resolve(spec.id + ".png");
            if (!checkOnly) {
                BufferedImage source = read(Path.of("art/source/" + spec.id + "-source.png"));
                savePng(normalize(source, spec), output);
                writeMetadata(spec);
            }
            BufferedImage sheet = read(output);
            validate(sheet, spec.id);
            sheets.add(sheet);
            System.out.printf("PASS %s: 256x128; 8 frames; binary alpha; feet y=60; clear gutters; %d bytes%n",
                    spec.id, Files.size(output));
        }
        if (!checkOnly) {
            savePng(contactSheet(sheets), PREVIEWS.resolve("characters-frames.png"));
            writeAnimationGif(sheets, PREVIEWS.resolve("characters-animation.gif"));
            System.out.println("Wrote art/previews/characters-frames.png and characters-animation.gif");
        }
    }

    private static BufferedImage normalize(BufferedImage source, CharacterSpec spec) throws IOException {
        List<BufferedImage> cells = new ArrayList<>();
        List<Bounds> bounds = new ArrayList<>();
        for (int frame = 0; frame < 8; frame++) {
            BufferedImage cell = sourceCell(source, frame);
            cleanAlpha(cell);
            // Separate the reference's detached shot/sparks from the character, retaining the staff tip.
            if (spec.id.equals("mage") && frame >= 6) {
                int cutoff = frame == 6 ? 370 : 350;
                for (int y = 0; y < cell.getHeight(); y++) {
                    for (int x = cutoff; x < cell.getWidth(); x++) cell.setRGB(x, y, 0);
                }
                keepLargestComponent(cell);
            }
            cells.add(cell);
            bounds.add(bounds(cell));
        }
        // A single scale per character avoids changing weapon/body size between poses.
        double scale = 40.0 / (bounds.getFirst().maxY - bounds.getFirst().minY);
        for (int i = 0; i < 8; i++) {
            Bounds b = bounds.get(i);
            scale = Math.min(scale, (ANCHOR_X - 2.0) / (spec.anchors[i] - b.minX));
            scale = Math.min(scale, (CELL - 2.0 - ANCHOR_X) / (b.maxX - spec.anchors[i]));
            scale = Math.min(scale, (BASELINE_Y - 2.0) / (b.maxY - b.minY));
        }
        BufferedImage sheet = new BufferedImage(CELL * 4, CELL * 2, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 8; i++) {
            BufferedImage cell = cells.get(i);
            Bounds b = bounds.get(i);
            int ox = i % 4 * CELL, oy = i / 4 * CELL;
            // Inverse nearest-neighbour sampling: preserve aspect ratio and hard pixel edges.
            for (int y = 0; y < CELL; y++) {
                int sy = (int) Math.floor(b.maxY + (y + .5 - BASELINE_Y) / scale);
                for (int x = 0; x < CELL; x++) {
                    int sx = (int) Math.floor(spec.anchors[i] + (x + .5 - ANCHOR_X) / scale);
                    if (sx >= 0 && sy >= 0 && sx < cell.getWidth() && sy < cell.getHeight()) {
                        sheet.setRGB(ox + x, oy + y, cell.getRGB(sx, sy));
                    }
                }
            }
        }
        if (spec.id.equals("mage")) exportMageProjectile(source, scale);
        System.out.printf("%s source scale=%.6f; idle body height=%.1f px%n", spec.id, scale,
                (bounds.getFirst().maxY - bounds.getFirst().minY) * scale);
        return sheet;
    }

    private static BufferedImage sourceCell(BufferedImage image, int frame) {
        int x0 = (int) Math.round(frame % 4 * image.getWidth() / 4.0);
        int x1 = (int) Math.round((frame % 4 + 1) * image.getWidth() / 4.0);
        int y0 = (int) Math.round(frame / 4 * image.getHeight() / 2.0);
        int y1 = (int) Math.round((frame / 4 + 1) * image.getHeight() / 2.0);
        BufferedImage copy = new BufferedImage(x1-x0, y1-y0, BufferedImage.TYPE_INT_ARGB);
        copy.setRGB(0,0,copy.getWidth(),copy.getHeight(),
                image.getRGB(x0,y0,copy.getWidth(),copy.getHeight(),null,0,copy.getWidth()),0,copy.getWidth());
        return copy;
    }

    private static void cleanAlpha(BufferedImage image) {
        for (int y=0; y<image.getHeight(); y++) for (int x=0; x<image.getWidth(); x++) {
            int argb=image.getRGB(x,y), r=argb>>16&255, g=argb>>8&255, b=argb&255;
            boolean fringe=r>180 && b>140 && g<110;
            image.setRGB(x,y,(argb>>>24)<192 || fringe ? 0 : argb|0xff000000);
        }
    }

    private static void keepLargestComponent(BufferedImage image) {
        int w=image.getWidth(), h=image.getHeight();
        boolean[] seen=new boolean[w*h], keep=new boolean[w*h];
        List<Integer> largest=List.of();
        for (int start=0; start<w*h; start++) {
            if (seen[start] || (image.getRGB(start%w,start/w)>>>24)==0) continue;
            List<Integer> queue=new ArrayList<>(); queue.add(start); seen[start]=true;
            for (int i=0; i<queue.size(); i++) {
                int at=queue.get(i), x=at%w, y=at/w;
                for (int dy=-1; dy<=1; dy++) for (int dx=-1; dx<=1; dx++) {
                    int nx=x+dx, ny=y+dy;
                    if (nx<0 || ny<0 || nx>=w || ny>=h) continue;
                    int next=ny*w+nx;
                    if (!seen[next] && (image.getRGB(nx,ny)>>>24)!=0) { seen[next]=true; queue.add(next); }
                }
            }
            if (queue.size()>largest.size()) largest=queue;
        }
        for (int at:largest) keep[at]=true;
        for (int at=0; at<w*h; at++) if (!keep[at]) image.setRGB(at%w,at/w,0);
    }

    private static void exportMageProjectile(BufferedImage source, double scale) throws IOException {
        BufferedImage cell=sourceCell(source,7); cleanAlpha(cell);
        for (int y=0; y<cell.getHeight(); y++) for (int x=0; x<350; x++) cell.setRGB(x,y,0);
        Bounds b=bounds(cell);
        BufferedImage effect=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        double cx=(b.minX+b.maxX)/2.0, cy=(b.minY+b.maxY)/2.0;
        for (int y=0; y<32; y++) for (int x=0; x<32; x++) {
            int sx=(int)Math.floor(cx+(x+.5-16)/scale), sy=(int)Math.floor(cy+(y+.5-16)/scale);
            if (sx>=350 && sy>=0 && sx<cell.getWidth() && sy<cell.getHeight()) effect.setRGB(x,y,cell.getRGB(sx,sy));
        }
        savePng(effect,Path.of("assets/textures/effects/mage-projectile.png"));
    }

    private static void validate(BufferedImage sheet, String id) {
        if (sheet.getWidth()!=256 || sheet.getHeight()!=128) throw new IllegalStateException(id+": sheet dimensions");
        for (int i=0; i<8; i++) {
            BufferedImage frame=sheet.getSubimage(i%4*CELL,i/4*CELL,CELL,CELL);
            Bounds b=bounds(frame);
            if (b.minX<1 || b.maxX>63 || b.minY<1 || b.maxY!=BASELINE_Y) {
                throw new IllegalStateException(id+" frame "+i+": clipping/baseline "+b);
            }
            for (int y=0; y<CELL; y++) for (int x=0; x<CELL; x++) {
                int pixel=frame.getRGB(x,y), a=pixel>>>24;
                if ((a!=0 && a!=255) || (a==0 && pixel!=0)) throw new IllegalStateException(id+": alpha/fringe");
            }
        }
    }

    private static void writeMetadata(CharacterSpec spec) throws IOException {
        String json=String.format(java.util.Locale.ROOT,"""
                {
                  "schemaVersion": 1,
                  "characterId": "%s",
                  "texture": "textures/characters/%s.png",
                  "frameWidth": 64,
                  "frameHeight": 64,
                  "columns": 4,
                  "rows": 2,
                  "frameOrder": "row-major-from-top-left",
                  "anchorTopLeftPixels": { "x": 32, "y": 60 },
                  "originBottomLeftPixels": { "x": 32, "y": 4 },
                  "defaultFacing": "right",
                  "leftFacing": "flip-horizontal",
                  "textureFilter": "Nearest",
                  "animations": {
                    "idle": { "frames": [0], "frameDurationSeconds": 0.12, "loop": true },
                    "walk": { "frames": [0, 1, 2, 3], "frameDurationSeconds": 0.12, "loop": true },
                    "attack": { "frames": [4, 5, 6, 7], "frameDurationSeconds": %.2f, "loop": false },
                    "skill": { "frames": [4, 5, 6, 7], "frameDurationSeconds": %.2f, "loop": false }
                  },
                  "combatTimingSource": "CombatSystem; independent from visual animation"
                }
                """,spec.id,spec.id,spec.actionMs/1000.0,spec.actionMs/1000.0);
        Files.createDirectories(DATA);
        Files.writeString(DATA.resolve(spec.id+".json"),json,StandardCharsets.UTF_8);
    }

    private static BufferedImage contactSheet(List<BufferedImage> sheets) {
        int zoom=3, heading=36, block=CELL*2*zoom+heading;
        BufferedImage output=new BufferedImage(CELL*4*zoom,block*2,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(output); checker(g,output.getWidth(),output.getHeight());
        for (int c=0; c<2; c++) {
            int top=c*block+heading;
            g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));
            g.drawString(CHARACTERS.get(c).name+" — 64 × 64 / frame; anchor (32,60)",12,top-12);
            g.drawImage(sheets.get(c),0,top,CELL*4*zoom,CELL*2*zoom,null);
            g.setColor(new Color(110,137,155));
            for (int x=0; x<=4; x++) g.drawLine(x*CELL*zoom,top,x*CELL*zoom,top+CELL*2*zoom-1);
            for (int y=0; y<2; y++) {
                int baseline=top+(y*CELL+BASELINE_Y)*zoom;
                g.drawLine(0,baseline,output.getWidth()-1,baseline);
                for (int x=0; x<4; x++) {
                    g.setColor(Color.LIGHT_GRAY); g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));
                    g.drawString(Integer.toString(y*4+x),x*CELL*zoom+6,top+y*CELL*zoom+16);
                    g.setColor(new Color(90,215,175)); int ax=(x*CELL+ANCHOR_X)*zoom;
                    g.drawLine(ax-4,baseline,ax+4,baseline); g.drawLine(ax,baseline-4,ax,baseline+4);
                }
            }
        }
        g.dispose(); return output;
    }

    private static BufferedImage animationFrame(List<BufferedImage> sheets, int timeMs) {
        BufferedImage output=new BufferedImage(640,624,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(output); checker(g,640,624);
        for (int c=0; c<2; c++) for (int row=0; row<2; row++) {
            CharacterSpec spec=CHARACTERS.get(c); int phase=timeMs%800;
            int index=row==0 ? timeMs/120%4 : phase<spec.actionMs*4 ? 4+phase/spec.actionMs : 0;
            int left=c*320+32, top=row*312+42;
            g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));
            g.drawString(spec.name+(row==0 ? " · Di chuyển" : " · Đánh / niệm phép"),c*320+14,row*312+27);
            g.drawImage(sheets.get(c),left,top,left+256,top+256,
                    index%4*CELL,index/4*CELL,(index%4+1)*CELL,(index/4+1)*CELL,null);
            g.setColor(new Color(90,215,175)); g.drawLine(left+124,top+240,left+132,top+240);
        }
        g.dispose(); return output;
    }

    private static void writeAnimationGif(List<BufferedImage> sheets, Path path) throws IOException {
        Files.createDirectories(path.getParent());
        TreeSet<Integer> events=new TreeSet<>();
        for (int t=0; t<=2400; t+=120) events.add(t);
        for (int start=0; start<2400; start+=800) for (CharacterSpec spec:CHARACTERS) {
            // Keep GIF delays >=20ms; game animation retains exact timings in JSON.
            for (int frame=0; frame<=4; frame++) events.add((start+frame*spec.actionMs+10)/20*20);
        }
        List<Integer> times=new ArrayList<>(events);
        ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream stream=ImageIO.createImageOutputStream(path.toFile())) {
            writer.setOutput(stream); writer.prepareWriteSequence(null);
            for (int i=0; i<times.size()-1; i++) {
                BufferedImage frame=animationFrame(sheets,times.get(i));
                IIOMetadata metadata=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame),null);
                IIOMetadataNode root=(IIOMetadataNode)metadata.getAsTree("javax_imageio_gif_image_1.0");
                IIOMetadataNode control=node(root,"GraphicControlExtension");
                control.setAttribute("disposalMethod","doNotDispose");
                control.setAttribute("userInputFlag","FALSE"); control.setAttribute("transparentColorFlag","FALSE");
                control.setAttribute("delayTime",Integer.toString((times.get(i+1)-times.get(i))/10));
                control.setAttribute("transparentColorIndex","0");
                if (i==0) {
                    IIOMetadataNode extension=new IIOMetadataNode("ApplicationExtension");
                    extension.setAttribute("applicationID","NETSCAPE"); extension.setAttribute("authenticationCode","2.0");
                    extension.setUserObject(new byte[]{1,0,0}); node(root,"ApplicationExtensions").appendChild(extension);
                }
                metadata.setFromTree("javax_imageio_gif_image_1.0",root);
                writer.writeToSequence(new IIOImage(frame,null,metadata),null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }

    private static IIOMetadataNode node(IIOMetadataNode parent, String name) {
        for (int i=0; i<parent.getLength(); i++) if (parent.item(i).getNodeName().equalsIgnoreCase(name)) {
            return (IIOMetadataNode)parent.item(i);
        }
        IIOMetadataNode child=new IIOMetadataNode(name); parent.appendChild(child); return child;
    }

    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    private static void checker(Graphics2D g, int width, int height) {
        for (int y=0; y<height; y+=16) for (int x=0; x<width; x+=16) {
            g.setColor(((x/16+y/16)&1)==0 ? new Color(37,46,60) : new Color(43,54,70)); g.fillRect(x,y,16,16);
        }
    }

    private static Bounds bounds(BufferedImage image) {
        Bounds b=new Bounds();
        for (int y=0; y<image.getHeight(); y++) for (int x=0; x<image.getWidth(); x++) {
            if ((image.getRGB(x,y)>>>24)>=192) b.include(x,y);
        }
        if (b.maxX<0) throw new IllegalStateException("Empty sprite"); return b;
    }

    private static BufferedImage read(Path path) throws IOException {
        BufferedImage image=ImageIO.read(path.toFile());
        if (image==null) throw new IOException("Not an image: "+path); return image;
    }

    private static void savePng(BufferedImage image, Path path) throws IOException {
        Files.createDirectories(path.getParent());
        if (!ImageIO.write(image,"png",path.toFile())) throw new IOException("PNG encoder unavailable");
    }

    private record CharacterSpec(String id,String name,double[] anchors,int actionMs) {}
    private static final class Bounds {
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=-1,maxY=-1;
        void include(int x,int y) {
            minX=Math.min(minX,x); minY=Math.min(minY,y); maxX=Math.max(maxX,x+1); maxY=Math.max(maxY,y+1);
        }
        @Override public String toString() { return "("+minX+","+minY+","+maxX+","+maxY+")"; }
    }
}
