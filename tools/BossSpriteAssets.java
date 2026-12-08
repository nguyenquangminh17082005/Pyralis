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

/** Boss art packing and presentation metadata; BossController remains the timing owner. */
final class BossSpriteAssets {
    static final int CELL=96, ANCHOR_X=48, GROUND_Y=90, CORE_Y=54, TAIL_MAX_Y=84;
    static final Path OUTPUT=Path.of("assets/textures/bosses");
    static final List<Boss> BOSSES=List.of(
        new Boss("ash-gate-warden","Vệ Binh Cổng Tro","Skeleton Knight","Chém quạt","Lao thẳng",false,true,
            "\"slash\": \"primary\", \"dash\": \"secondary\"",
            new int[]{0xff09090c,0xff343035,0xff565056,0xff7e777d,0xffb1a7ab,0xff3b2b24,0xff66432c,0xff986b46,0xffb9a58a,0xffe2d6bc,0xffffefcf,0xff5d2529,0xff8f4036,0xffb36d45,0xffff8b24,0xffffd15a}),
        new Boss("soulbound-hierophant","Tư Tế Giam Hồn","Lich King","Quạt 3 đạn","Vòng 8 đạn",false,false,
            "\"fan3\": \"primary\", \"ring8\": \"secondary\"",
            new int[]{0xff0b090f,0xff2d1b2c,0xff461f3d,0xff62334f,0xff8b5068,0xff82716e,0xffc6b9a8,0xffffefce,0xff7b5c32,0xffb38c4d,0xffdac28d,0xff4a2d20,0xff79563a,0xffc82362,0xfff2699c,0xff45434c}),
        new Boss("old-king-spirit","Ý Thức Vua Cũ","Linh hồn","Quạt 5 / vòng 8 đạn","Lao linh hồn",true,true,
            "\"fan5\": \"primary\", \"ring8\": \"primary\", \"dash\": \"secondary\"",
            new int[]{0xff090f10,0xff233f3e,0xff497771,0xff6a9d8d,0xff9bc6ac,0xffd9e4c8,0xfffff3d5,0xff8a603a,0xffb28954,0xffddbd83,0xffff8b2c,0xffffd46b,0xfffff4be,0xff4d3020}));

    static List<Sheet> build(boolean checkOnly)throws IOException {
        List<Sheet> result=new ArrayList<>();
        for(Boss b:BOSSES) {
            Path path=OUTPUT.resolve(b.id+".png");
            if(!checkOnly){save(normalize(read(Path.of("art/source/bosses/"+b.id+".png")),b),path);metadata(b);}
            BufferedImage image=read(path);validate(image,b);result.add(new Sheet(b,image));
            System.out.printf("PASS %s: 384x288, 12 frames, %s, %d bytes%n",b.id,b.floating?"stable chest core":"feet y=90",Files.size(path));
        }
        return result;
    }

    private static BufferedImage normalize(BufferedImage source,Boss boss) {
        List<BufferedImage> cells=new ArrayList<>();List<Bounds> boxes=new ArrayList<>();double[] px=new double[12],py=new double[12];
        for(int f=0;f<12;f++) {
            int x0=(int)Math.round(f%4*source.getWidth()/4.0),x1=(int)Math.round((f%4+1)*source.getWidth()/4.0);
            int y0=(int)Math.round(f/4*source.getHeight()/3.0),y1=(int)Math.round((f/4+1)*source.getHeight()/3.0);
            BufferedImage cell=new BufferedImage(x1-x0,y1-y0,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<cell.getHeight();y++)for(int x=0;x<cell.getWidth();x++){int p=source.getRGB(x+x0,y+y0);if((p>>>24)>=192)cell.setRGB(x,y,nearest(p,boss.palette));}
            removeSpecks(cell);Bounds box=bounds(cell);cells.add(cell);boxes.add(box);
            if(boss.floating){double[] core=core(cell);px[f]=core[0];py[f]=core[1];continue;}
            Bounds feet=new Bounds();int band=Math.max(8,(int)((box.maxY-box.minY)*.06));
            for(int y=box.maxY-band;y<box.maxY;y++)for(int x=box.minX;x<box.maxX;x++)if((cell.getRGB(x,y)>>>24)!=0)feet.include(x,y);
            px[f]=(feet.minX+feet.maxX)/2.0;py[f]=box.maxY;
            // A lunging knight's rear boot must not pull the whole pose's body pivot backwards.
            if(boss.dash&&f==10)px[f]=(box.minX+box.maxX)/2.0;
        }
        double[] heights=new double[4];for(int f=0;f<4;f++)heights[f]=boxes.get(f).maxY-boxes.get(f).minY;Arrays.sort(heights);
        double body=(heights[1]+heights[2])/2.0,scale=64.0/body;int targetY=boss.floating?CORE_Y:GROUND_Y;
        for(int f=0;f<12;f++) {
            Bounds b=boxes.get(f);double before=scale;scale=Math.min(scale,46.0/(px[f]-b.minX));scale=Math.min(scale,46.0/(b.maxX-px[f]));
            scale=Math.min(scale,(targetY-2.0)/(py[f]-b.minY));
            if(boss.floating)scale=Math.min(scale,(TAIL_MAX_Y-targetY)/(b.maxY-py[f]));
            if(scale<before)System.out.printf("%s fit frame=%d anchor=(%.1f,%.1f) bounds=(%d,%d,%d,%d)%n",boss.id,f,px[f],py[f],b.minX,b.minY,b.maxX,b.maxY);
        }
        BufferedImage sheet=new BufferedImage(384,288,BufferedImage.TYPE_INT_ARGB);
        for(int f=0;f<12;f++)for(int y=0;y<CELL;y++)for(int x=0;x<CELL;x++) {
            BufferedImage cell=cells.get(f);int sx=(int)Math.floor(px[f]+(x+.5-ANCHOR_X)/scale),sy=(int)Math.floor(py[f]+(y+.5-targetY)/scale);
            if(sx>=0&&sy>=0&&sx<cell.getWidth()&&sy<cell.getHeight())sheet.setRGB(f%4*CELL+x,f/4*CELL+y,cell.getRGB(sx,sy));
        }
        System.out.printf("%s body=%.1f px, scale=%.5f%n",boss.id,body*scale,scale);return sheet;
    }
    private static int nearest(int p,int[] palette) {
        int best=palette[0],distance=Integer.MAX_VALUE;for(int c:palette){int r=(p>>16&255)-(c>>16&255),g=(p>>8&255)-(c>>8&255),b=(p&255)-(c&255),d=r*r+g*g+b*b;if(d<distance){best=c;distance=d;}}return best;
    }
    private static double[] core(BufferedImage image) {
        double xSum=0,ySum=0;int count=0;
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++) {
            int p=image.getRGB(x,y),r=p>>16&255,g=p>>8&255,b=p&255;
            if((p>>>24)!=0&&r>=210&&g>=70&&g<=190&&b<=90&&r>g+40){xSum+=x+.5;ySum+=y+.5;count++;}
        }
        if(count==0)throw new IllegalStateException("Missing spirit chest core");return new double[]{xSum/count,ySum/count};
    }
    private static void removeSpecks(BufferedImage image) {
        int w=image.getWidth(),h=image.getHeight();boolean[] seen=new boolean[w*h],keep=new boolean[w*h];List<Integer> largest=List.of();
        for(int start=0;start<w*h;start++) {
            if(seen[start]||(image.getRGB(start%w,start/w)>>>24)==0)continue;List<Integer> queue=new ArrayList<>();queue.add(start);seen[start]=true;
            for(int i=0;i<queue.size();i++){int at=queue.get(i),x=at%w,y=at/w;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){int nx=x+dx,ny=y+dy;if(nx<0||ny<0||nx>=w||ny>=h)continue;int next=ny*w+nx;if(!seen[next]&&(image.getRGB(nx,ny)>>>24)!=0){seen[next]=true;queue.add(next);}}
            }
            if(queue.size()>largest.size())largest=queue;
        }
        for(int at:largest)keep[at]=true;
        for(int at=0;at<w*h;at++)if(!keep[at])image.setRGB(at%w,at/w,0);
    }
    private static void validate(BufferedImage image,Boss boss) {
        if(image.getWidth()!=384||image.getHeight()!=288)throw new IllegalStateException(boss.id+": dimensions");HashSet<Integer> colors=new HashSet<>();
        for(int f=0;f<12;f++) {
            BufferedImage cell=image.getSubimage(f%4*CELL,f/4*CELL,CELL,CELL);Bounds b=bounds(cell);
            if(b.minX<1||b.maxX>95||b.minY<1||(!boss.floating&&b.maxY!=GROUND_Y)||(boss.floating&&b.maxY>TAIL_MAX_Y))throw new IllegalStateException(boss.id+": anchor/clipping frame "+f);
            if(boss.floating){double[] c=core(cell);if(Math.abs(c[0]-ANCHOR_X)>1.25||Math.abs(c[1]-CORE_Y)>1.25)throw new IllegalStateException("Unstable spirit core frame "+f);}
            for(int y=0;y<CELL;y++)for(int x=0;x<CELL;x++){int p=cell.getRGB(x,y),a=p>>>24;if((a!=0&&a!=255)||(a==0&&p!=0))throw new IllegalStateException(boss.id+": alpha");if(a!=0)colors.add(p);}
        }
        if(colors.size()>boss.palette.length)throw new IllegalStateException(boss.id+": palette");
    }
    private static void metadata(Boss b)throws IOException {
        String json=String.format(Locale.ROOT,"""
            {
              "schemaVersion": 1, "bossAssetId": "%s", "texture": "textures/bosses/%s.png",
              "frameWidth": 96, "frameHeight": 96, "columns": 4, "rows": 3,
              "frameOrder": "row-major-from-top-left", "defaultFacing": "right", "leftFacing": "flip-horizontal",
              "anchorTopLeftPixels": {"x":48,"y":90}, "originBottomLeftPixels": {"x":48,"y":6},
              "floating": %s, "textureFilter": "Nearest",
              "animations": {
                "idle":{"frames":[0],"frameDurationSeconds":0.16,"loop":true},
                "move":{"frames":[0,1,2,3],"frameDurationSeconds":0.16,"loop":true},
                "primaryTelegraph":{"frames":[4,5],"phaseProgressSplit":0.5},
                "primaryAttack":{"frames":[6,7],"frameDurationSeconds":0.10,"loop":false},
                "primaryRecover":{"frames":[7]},
                "secondaryTelegraph":{"frames":[8,9],"phaseProgressSplit":0.5},
                "secondaryAttack":{"frames":%s,"frameDurationSeconds":0.10,"loop":%s},
                "secondaryRecover":{"frames":[11]}
              },
              "patternBindings":{%s},
              "referenceAiTiming":{
                "phase1":{"telegraphSeconds":0.70,"recoverSeconds":0.90},
                "phase2":{"telegraphSeconds":0.55,"recoverSeconds":0.70},
                "dashMaxSeconds":0.40,"directionLock":"end-of-telegraph"
              },
              "alignment":{"mode":"%s","chestCoreTopLeftPixels":{"x":48,"y":54},"tailMaxY":84},
              "timingSource":"BossController phase progress and attack events; art never applies damage"
            }
            """,b.id,b.id,b.floating,b.dash?"[10]":"[10,11]",b.dash,b.bindings,b.floating?"chest-core":"feet");
        Path path=Path.of("assets/data/animations/bosses/"+b.id+".json");Files.createDirectories(path.getParent());Files.writeString(path,json,StandardCharsets.UTF_8);
    }
    private static Bounds bounds(BufferedImage image){Bounds b=new Bounds();for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if((image.getRGB(x,y)>>>24)!=0)b.include(x,y);if(b.maxX<0)throw new IllegalStateException("Empty frame");return b;}
    static BufferedImage read(Path path)throws IOException {var image=ImageIO.read(path.toFile());if(image==null)throw new IOException("Invalid PNG: "+path);return image;}
    static void save(BufferedImage image,Path path)throws IOException {Files.createDirectories(path.getParent());if(!ImageIO.write(image,"png",path.toFile()))throw new IOException("PNG writer unavailable");}
    record Boss(String id,String name,String concept,String primary,String secondary,boolean floating,boolean dash,String bindings,int[] palette){}
    record Sheet(Boss boss,BufferedImage image){}
    private static final class Bounds{int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=-1,maxY=-1;void include(int x,int y){minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x+1);maxY=Math.max(maxY,y+1);}}
}
