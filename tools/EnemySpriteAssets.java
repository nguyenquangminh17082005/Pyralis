import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Enemy artwork normalization and presentation metadata; no AI or damage code. */
final class EnemySpriteAssets {
    static final int CELL=64, ANCHOR_X=32, BASELINE_Y=60;
    static final Path OUTPUT=Path.of("assets/textures/enemies");
    static final List<Enemy> ENEMIES=List.of(
        new Enemy("ash-soldier","Lính Tro","Cận chiến",400,700,new int[]{0xff09090c,0xff3a3538,0xff686266,0xff9b9598,0xff35282b,0xff5b4035,0xff704d32,0xffa17852,0xff934c38,0xffb76943,0xffff8b24,0xffffd15a}),
        new Enemy("cinder-archer","Cung Thủ Tàn","Cung / vật lý",550,900,new int[]{0xff080a09,0xff3f4723,0xff59632c,0xff7d8640,0xff3c2b1d,0xff63442c,0xff926033,0xffbb8a40,0xffefbb8a,0xffffbf30,0xff747d83,0xffd5d9d9}),
        new Enemy("lost-priest","Tu Sĩ Lạc Hồn","Trượng / phép",650,1000,new int[]{0xff0c090e,0xff411923,0xff6b2133,0xff8f3c49,0xff877a7b,0xffc3b5af,0xffffedce,0xff372118,0xff6d4b2c,0xffbd1025,0xffff731f,0xffffc644}));

    static List<Sheet> build(boolean checkOnly) throws IOException {
        List<Sheet> result=new ArrayList<>();
        for (Enemy e:ENEMIES) {
            Path output=OUTPUT.resolve(e.id+".png");
            if (!checkOnly) {
                save(normalize(read(Path.of("art/source/enemies/"+e.id+".png")),e),output);
                writeMetadata(e);
            }
            BufferedImage image=read(output); validate(image,e);
            result.add(new Sheet(e,image));
            System.out.printf("PASS %s: 256x128, 8 frames, foot baseline y=60, %d bytes%n",e.id,Files.size(output));
        }
        return result;
    }

    private static BufferedImage normalize(BufferedImage source,Enemy enemy) {
        List<BufferedImage> cells=new ArrayList<>(); List<Bounds> bounds=new ArrayList<>(); double[] anchors=new double[8];
        for (int f=0;f<8;f++) {
            int x0=(int)Math.round(f%4*source.getWidth()/4.0), x1=(int)Math.round((f%4+1)*source.getWidth()/4.0);
            int y0=(int)Math.round(f/4*source.getHeight()/2.0), y1=(int)Math.round((f/4+1)*source.getHeight()/2.0);
            BufferedImage cell=new BufferedImage(x1-x0,y1-y0,BufferedImage.TYPE_INT_ARGB);
            for (int y=0;y<cell.getHeight();y++) for (int x=0;x<cell.getWidth();x++) {
                int p=source.getRGB(x+x0,y+y0); if((p>>>24)>=192) cell.setRGB(x,y,nearest(p,enemy.palette));
            }
            removeSpecks(cell); Bounds b=bounds(cell); Bounds feet=new Bounds();
            int band=(int)Math.max(8,(b.maxY-b.minY)*.12);
            for (int y=b.maxY-band;y<b.maxY;y++) for (int x=b.minX;x<b.maxX;x++) if((cell.getRGB(x,y)>>>24)!=0) feet.include(x,y);
            anchors[f]=(feet.minX+feet.maxX)/2.0; cells.add(cell); bounds.add(b);
        }
        double[] heights=new double[4]; for(int i=0;i<4;i++) heights[i]=bounds.get(i).maxY-bounds.get(i).minY;
        Arrays.sort(heights); double bodyHeight=(heights[1]+heights[2])/2; double scale=40.0/bodyHeight;
        for (int f=0;f<8;f++) {
            Bounds b=bounds.get(f);
            scale=Math.min(scale,30.0/(anchors[f]-b.minX)); scale=Math.min(scale,30.0/(b.maxX-anchors[f]));
            scale=Math.min(scale,58.0/(b.maxY-b.minY));
        }
        BufferedImage sheet=new BufferedImage(256,128,BufferedImage.TYPE_INT_ARGB);
        for (int f=0;f<8;f++) for (int y=0;y<CELL;y++) for (int x=0;x<CELL;x++) {
            BufferedImage cell=cells.get(f);
            int sx=(int)Math.floor(anchors[f]+(x+.5-ANCHOR_X)/scale), sy=(int)Math.floor(bounds.get(f).maxY+(y+.5-BASELINE_Y)/scale);
            if(sx>=0&&sy>=0&&sx<cell.getWidth()&&sy<cell.getHeight()) sheet.setRGB(f%4*CELL+x,f/4*CELL+y,cell.getRGB(sx,sy));
        }
        System.out.printf("%s: body %.1f px, source feet X=%s%n",enemy.id,bodyHeight*scale,Arrays.toString(anchors));
        return sheet;
    }

    private static int nearest(int p,int[] palette) {
        int best=palette[0], distance=Integer.MAX_VALUE;
        for (int c:palette) { int r=(p>>16&255)-(c>>16&255), g=(p>>8&255)-(c>>8&255), b=(p&255)-(c&255); int d=r*r+g*g+b*b; if(d<distance){distance=d;best=c;} }
        return best;
    }
    private static void removeSpecks(BufferedImage image) {
        int w=image.getWidth(),h=image.getHeight(); boolean[] seen=new boolean[w*h];
        for(int start=0;start<w*h;start++) {
            if(seen[start]||(image.getRGB(start%w,start/w)>>>24)==0)continue;
            List<Integer> queue=new ArrayList<>(); queue.add(start); seen[start]=true;
            for(int i=0;i<queue.size();i++) {
                int at=queue.get(i),x=at%w,y=at/w;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++) {
                    int nx=x+dx,ny=y+dy; if(nx<0||ny<0||nx>=w||ny>=h)continue; int next=ny*w+nx;
                    if(!seen[next]&&(image.getRGB(nx,ny)>>>24)!=0){seen[next]=true;queue.add(next);}
                }
            }
            if(queue.size()<48)for(int at:queue)image.setRGB(at%w,at/w,0);
        }
    }
    private static void validate(BufferedImage image,Enemy e) {
        if(image.getWidth()!=256||image.getHeight()!=128)throw new IllegalStateException(e.id+": dimensions");
        HashSet<Integer> palette=new HashSet<>();
        for(int f=0;f<8;f++) {
            BufferedImage cell=image.getSubimage(f%4*64,f/4*64,64,64); Bounds b=bounds(cell);
            if(b.minX<1||b.maxX>63||b.minY<1||b.maxY!=60)throw new IllegalStateException(e.id+": frame "+f+" cropped or wrong foot baseline");
            for(int y=0;y<64;y++)for(int x=0;x<64;x++) {
                int p=cell.getRGB(x,y),a=p>>>24; if((a!=0&&a!=255)||(a==0&&p!=0))throw new IllegalStateException(e.id+": alpha"); if(a!=0)palette.add(p);
            }
        }
        if(palette.size()>e.palette.length)throw new IllegalStateException(e.id+": palette");
    }
    private static void writeMetadata(Enemy e) throws IOException {
        String json=String.format(Locale.ROOT,"""
            {
              "schemaVersion": 1, "enemyAssetId": "%s", "texture": "textures/enemies/%s.png",
              "frameWidth": 64, "frameHeight": 64, "columns": 4, "rows": 2,
              "frameOrder": "row-major-from-top-left", "defaultFacing": "right", "leftFacing": "flip-horizontal",
              "anchorTopLeftPixels": { "x": 32, "y": 60 }, "originBottomLeftPixels": { "x": 32, "y": 4 },
              "textureFilter": "Nearest",
              "animations": {
                "idle": { "frames": [0], "frameDurationSeconds": 0.14, "loop": true },
                "walk": { "frames": [0,1,2,3], "frameDurationSeconds": 0.14, "loop": true },
                "telegraph": { "frames": [4,5], "frameDurationSeconds": %.3f, "loop": false },
                "attack": { "frames": [6,7], "frameDurationSeconds": 0.10, "loop": false },
                "recover": { "frames": [7], "frameDurationSeconds": 0.10, "loop": true }
              },
              "referenceAiTiming": { "telegraphSeconds": %.2f, "recoverSeconds": %.2f },
              "attackEventFrame": 6,
              "timingSource": "MobController state/progress; animation never adds wind-up or applies damage"
            }
            """,e.id,e.id,e.telegraphMs/2000.0,e.telegraphMs/1000.0,e.recoverMs/1000.0);
        Path path=Path.of("assets/data/animations/enemies/"+e.id+".json"); Files.createDirectories(path.getParent()); Files.writeString(path,json,StandardCharsets.UTF_8);
    }
    private static Bounds bounds(BufferedImage image) {
        Bounds b=new Bounds(); for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if((image.getRGB(x,y)>>>24)!=0)b.include(x,y);
        if(b.maxX<0)throw new IllegalStateException("Empty sprite"); return b;
    }
    static BufferedImage read(Path path)throws IOException {var image=ImageIO.read(path.toFile());if(image==null)throw new IOException("Invalid PNG: "+path);return image;}
    static void save(BufferedImage image,Path path)throws IOException {Files.createDirectories(path.getParent());if(!ImageIO.write(image,"png",path.toFile()))throw new IOException("PNG writer unavailable");}
    record Enemy(String id,String name,String role,int telegraphMs,int recoverMs,int[] palette){}
    record Sheet(Enemy enemy,BufferedImage image){}
    private static final class Bounds {int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=-1,maxY=-1;void include(int x,int y){minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x+1);maxY=Math.max(maxY,y+1);}}
}
