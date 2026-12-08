import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Offline movement and sequential ability-pose clips, using phase-one reference timings. */
final class BossSpritePreview {
    private final List<BossSpriteAssets.Sheet> sheets;
    private BossSpritePreview(List<BossSpriteAssets.Sheet> sheets){this.sheets=sheets;}
    static void write(List<BossSpriteAssets.Sheet> sheets)throws IOException {
        var preview=new BossSpritePreview(sheets);
        BossSpriteAssets.save(preview.contact(),Path.of("art/previews/bosses-frames.png"));
        SpriteGifWriter.write(Path.of("art/previews/bosses-animation.gif"),4400,40,preview::animation);
    }
    private BufferedImage contact() {
        BufferedImage image=new BufferedImage(768,1836,BufferedImage.TYPE_INT_RGB);Graphics2D g=graphics(image);checker(g,768,1836);
        for(int i=0;i<3;i++) {
            var s=sheets.get(i);int top=i*612+36;
            g.setColor(Color.WHITE);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));g.drawString(s.boss().name()+" — 96×96 / frame; ground (48,90)",12,top-12);
            g.drawImage(s.image(),0,top,768,576,null);g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));
            for(int f=0;f<12;f++) {
                int x=f%4*192,y=top+f/4*192;g.setColor(new Color(98,117,132));g.drawRect(x,y,192,192);
                g.setColor(Color.LIGHT_GRAY);g.drawString(Integer.toString(f),x+5,y+16);
                g.setColor(new Color(90,215,175));g.drawLine(x+92,y+180,x+100,y+180);g.drawLine(x+96,y+176,x+96,y+184);
                if(s.boss().floating()){g.setColor(new Color(255,139,44));g.drawLine(x+94,y+108,x+98,y+108);}
            }
        }
        g.dispose();return image;
    }
    private BufferedImage animation(int timeMs) {
        BufferedImage image=new BufferedImage(768,560,BufferedImage.TYPE_INT_RGB);Graphics2D g=graphics(image);checker(g,768,560);
        boolean secondary=timeMs>=2200;int local=timeMs%2200;
        for(int col=0;col<3;col++) {
            var s=sheets.get(col);var b=s.boss();int left=col*256;
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,17));g.setColor(Color.WHITE);g.drawString(b.name(),left+10,25);
            g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));g.setColor(new Color(184,198,212));g.drawString(b.concept(),left+10,46);
            g.drawString(b.floating()?"Lơ lửng / đổi hướng":"Di chuyển / đổi hướng",left+10,66);
            draw(g,s.image(),timeMs/160%4,left+128,250,secondary);
            int base=secondary?8:4,pose=0,age=local-200;String phase="Chờ";Color color=new Color(184,198,212);int shift=0;
            boolean dash=secondary&&b.dash();int activeMs=dash?400:100;
            if(age>=0&&age<700){pose=base+age*2/700;phase="Báo đòn 0,70 s";color=new Color(255,192,55);}
            else if(age>=700&&age<700+activeMs) {
                pose=base+2;phase=dash?"Lao — tư thế":"Ra đòn";color=new Color(255,117,80);
                if(dash)shift=(age-700)*16/400;
            } else if(age>=700+activeMs&&age<700+(dash?400:0)+900) {
                pose=base+3;phase="Hồi thế 0,90 s";if(dash)shift=16;
            }
            g.setColor(Color.WHITE);g.drawString((secondary?b.secondary():b.primary())+" · P1",left+10,302);
            g.setColor(color);g.drawString(phase,left+10,324);draw(g,s.image(),pose,left+128+shift,520,false);
            g.setColor(new Color(79,99,117));g.drawLine(left+24,250,left+232,250);g.drawLine(left+24,520,left+232,520);
        }
        g.dispose();return image;
    }
    private static void draw(Graphics2D g,BufferedImage image,int f,int x,int ground,boolean flip) {
        int sx=f%4*96,sy=f/4*96;g.drawImage(image,x-96,ground-180,x+96,ground+12,flip?sx+96:sx,sy,flip?sx:sx+96,sy+96,null);
    }
    private static Graphics2D graphics(BufferedImage image){Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);return g;}
    private static void checker(Graphics2D g,int w,int h){for(int y=0;y<h;y+=16)for(int x=0;x<w;x+=16){g.setColor(((x/16+y/16)&1)==0?new Color(37,46,60):new Color(43,54,70));g.fillRect(x,y,16,16);}}
}
