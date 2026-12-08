import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/** Normalizes AI-generated icons and plates, then packs one libGDX atlas. */
final class UiAtlasBuilder {
    static final Path ROOT=Path.of("assets/ui");
    record Region(String name,BufferedImage image,int[] split,int[] pad,int x,int y){}
    static final List<Region> REGIONS=new ArrayList<>();
    private static final int[] PALETTE={0xff101219,0xff242b34,0xff36231c,0xff754026,0xffac653b,0xffe49b60,0xff5c6577,0xff949daf,0xffdce3e8,0xfffff5d8,0xff8d600a,0xffc99820,0xfff9d85b,0xfffff2ac,0xff791c27,0xffc4313e,0xffee6060,0xffffb2a0,0xff12456c,0xff008fc9,0xff31d9e5,0xff99edff,0xff2b56a4,0xffe97d0b,0xffffc035,0xff7b7e88,0xff81502d,0xffbc7c3e,0xff171d28,0xff2a333d,0xff6e737d,0xffb58a4b};
    static void build()throws Exception {
        REGIONS.clear();Files.createDirectories(ROOT.resolve("icons"));
        String[] gear={"sword-bronze","sword-silver","sword-gold","staff-bronze","staff-silver","staff-gold","armor-bronze","armor-silver","armor-gold"};
        String[] utility={"hp-potion","mp-potion","gold","skill-ash-cleave","skill-primordial-flame","dash","hp","mp","stamina"};
        icons("gear-icons",gear);icons("utility-icons",utility);
        BufferedImage diamond=read(Path.of("art/source/ui/diamond-icons.png"));
        String[] diamondNames={"sword-diamond","staff-diamond","armor-diamond"};
        for(int i=0;i<3;i++){BufferedImage c=cell(diamond,i,3,1),icon=scale(c,bounds(c),32,32,true);add("icon-"+diamondNames[i],icon,null,null);ImageIO.write(icon,"png",ROOT.resolve("icons/"+diamondNames[i]+".png").toFile());}
        BufferedImage plates=read(Path.of("art/source/ui/ui-plates.png"));String[] names={"button-up","button-over","button-down","button-disabled","bar-back","panel"};
        for(int i=0;i<6;i++) {
            BufferedImage cell=cell(plates,i,3,2);int[] b=bounds(cell);int w=i==5?64:128,h=i==5?64:i==4?24:32;
            BufferedImage image=scale(cell,b,w,h,false);int edge=i==4?6:8;
            if(i==4){Graphics2D g=image.createGraphics();g.setColor(new Color(0xff171d28,true));g.fillRect(6,6,w-12,h-12);g.dispose();}
            add(names[i],image,new int[]{edge,edge,edge,edge},i<4?new int[]{12,12,6,6}:new int[]{edge,edge,edge,edge});
        }
        add("slot",slot(0xff59616d),new int[]{4,4,4,4},new int[]{4,4,4,4});
        add("slot-bronze",slot(0xffac653b),new int[]{4,4,4,4},new int[]{4,4,4,4});
        add("slot-silver",slot(0xffbcc8d6),new int[]{4,4,4,4},new int[]{4,4,4,4});
        add("slot-gold",slot(0xffebc357),new int[]{4,4,4,4},new int[]{4,4,4,4});
        add("slot-diamond",slot(0xff31d9e5),new int[]{4,4,4,4},new int[]{4,4,4,4});
        add("fill-hp",fill(0xffc4313e,0xffee6060,0xff791c27),null,null);
        add("fill-mp",fill(0xff008fc9,0xff31d9e5,0xff12456c),null,null);
        add("fill-stamina",fill(0xffc99820,0xfff9d85b,0xff8d600a),null,null);
        BufferedImage white=new BufferedImage(1,1,BufferedImage.TYPE_INT_ARGB);white.setRGB(0,0,0xffffffff);add("white",white,null,null);pack();
    }
    private static void icons(String source,String[] names)throws Exception {
        BufferedImage image=read(Path.of("art/source/ui/"+source+".png"));
        for(int i=0;i<9;i++) {BufferedImage c=cell(image,i,3,3),icon=scale(c,bounds(c),32,32,true);add("icon-"+names[i],icon,null,null);ImageIO.write(icon,"png",ROOT.resolve("icons/"+names[i]+".png").toFile());}
    }
    private static void add(String name,BufferedImage image,int[] split,int[] pad){REGIONS.add(new Region(name,image,split,pad,0,0));}
    private static BufferedImage scale(BufferedImage source,int[] b,int w,int h,boolean fit) {
        BufferedImage result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        double scale=fit?Math.min((w-4.0)/(b[2]-b[0]),(h-4.0)/(b[3]-b[1])):1;
        int dw=fit?(int)Math.round((b[2]-b[0])*scale):w,dh=fit?(int)Math.round((b[3]-b[1])*scale):h,left=(w-dw)/2,top=(h-dh)/2;
        for(int y=0;y<dh;y++)for(int x=0;x<dw;x++) {
            int sx=b[0]+Math.min(b[2]-b[0]-1,(int)((x+.5)*(b[2]-b[0])/dw)),sy=b[1]+Math.min(b[3]-b[1]-1,(int)((y+.5)*(b[3]-b[1])/dh));
            int p=source.getRGB(sx,sy);if((p>>>24)>=192)result.setRGB(x+left,y+top,nearest(p));
        }
        return result;
    }
    private static BufferedImage cell(BufferedImage source,int i,int cols,int rows) {
        int x=(int)Math.round(i%cols*source.getWidth()/(double)cols),y=(int)Math.round(i/cols*source.getHeight()/(double)rows);
        int r=(int)Math.round((i%cols+1)*source.getWidth()/(double)cols),d=(int)Math.round((i/cols+1)*source.getHeight()/(double)rows);
        return source.getSubimage(x,y,r-x,d-y);
    }
    private static int[] bounds(BufferedImage image) {
        int l=image.getWidth(),t=image.getHeight(),r=0,b=0;
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if((image.getRGB(x,y)>>>24)>=192){l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x+1);b=Math.max(b,y+1);}
        if(r<=l||b<=t)throw new IllegalStateException("Empty UI element");return new int[]{l,t,r,b};
    }
    private static int nearest(int p) {
        int best=PALETTE[0],distance=Integer.MAX_VALUE;
        for(int c:PALETTE){int r=(p>>16&255)-(c>>16&255),g=(p>>8&255)-(c>>8&255),b=(p&255)-(c&255),d=r*r+g*g+b*b;if(d<distance){best=c;distance=d;}}return best;
    }
    private static BufferedImage slot(int border) {
        BufferedImage image=new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();
        g.setColor(new Color(0xff101219,true));g.fillRect(2,0,28,32);g.fillRect(0,2,32,28);
        g.setColor(new Color(border,true));g.fillRect(2,2,28,28);g.setColor(new Color(0xff171d28,true));g.fillRect(4,4,24,24);g.dispose();return image;
    }
    private static BufferedImage fill(int color,int light,int dark) {
        BufferedImage image=new BufferedImage(8,12,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<12;y++)for(int x=0;x<8;x++)image.setRGB(x,y,y<2?light:y>9?dark:color);return image;
    }
    private static void pack()throws Exception {
        List<Region> packed=new ArrayList<>();int x=2,y=2,row=0;
        for(Region r:REGIONS){int w=r.image.getWidth(),h=r.image.getHeight();if(x+w+2>512){x=2;y+=row+2;row=0;}packed.add(new Region(r.name,r.image,r.split,r.pad,x,y));x+=w+2;row=Math.max(row,h);}
        int height=1;while(height<y+row+2)height*=2;BufferedImage page=new BufferedImage(512,height,BufferedImage.TYPE_INT_ARGB);Graphics2D g=page.createGraphics();
        StringBuilder atlas=new StringBuilder("pyralis-ui.png\nsize: 512, "+height+"\nformat: RGBA8888\nfilter: Nearest, Nearest\nrepeat: none\n");
        StringBuilder json=new StringBuilder("{\"schemaVersion\":1,\"page\":\"pyralis-ui.png\",\"regions\":[\n");
        for(int i=0;i<packed.size();i++){Region r=packed.get(i);g.drawImage(r.image,r.x,r.y,null);atlas.append(r.name+"\n  rotate: false\n  xy: "+r.x+", "+r.y+"\n  size: "+r.image.getWidth()+", "+r.image.getHeight()+"\n  orig: "+r.image.getWidth()+", "+r.image.getHeight()+"\n  offset: 0, 0\n  index: -1\n");if(r.split!=null){atlas.append("  split: "+csv(r.split)+"\n  pad: "+csv(r.pad)+"\n");}json.append((i==0?"":",\n")+"{\"name\":\""+r.name+"\",\"x\":"+r.x+",\"y\":"+r.y+",\"width\":"+r.image.getWidth()+",\"height\":"+r.image.getHeight()+"}");}
        g.dispose();ImageIO.write(page,"png",ROOT.resolve("pyralis-ui.png").toFile());Files.writeString(ROOT.resolve("pyralis-ui.atlas"),atlas,StandardCharsets.UTF_8);Files.writeString(ROOT.resolve("regions.json"),json+"\n]}\n",StandardCharsets.UTF_8);REGIONS.clear();REGIONS.addAll(packed);
        System.out.println("UI atlas: 21 icons, 15 UI regions, "+page.getWidth()+"x"+page.getHeight());
    }
    private static String csv(int[] v){return v[0]+", "+v[1]+", "+v[2]+", "+v[3];}
    static BufferedImage read(Path path)throws Exception {var image=ImageIO.read(path.toFile());if(image==null)throw new IllegalStateException("Invalid PNG: "+path);return image;}
}
