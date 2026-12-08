import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Offline preview of walking and MobController presentation phases. */
final class EnemySpritePreview {
    private final List<EnemySpriteAssets.Sheet> sheets;
    private EnemySpritePreview(List<EnemySpriteAssets.Sheet> sheets){this.sheets=sheets;}
    static void write(List<EnemySpriteAssets.Sheet> sheets)throws IOException {
        var preview=new EnemySpritePreview(sheets);
        EnemySpriteAssets.save(preview.contact(),Path.of("art/previews/enemies-frames.png"));
        SpriteGifWriter.write(Path.of("art/previews/enemies-animation.gif"),2400,20,preview::animation);
    }

    private BufferedImage contact() {
        BufferedImage image=new BufferedImage(768,1260,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(image); checker(g,768,1260);
        for(int i=0;i<sheets.size();i++) {
            var s=sheets.get(i); int top=i*420+36;
            g.setColor(Color.WHITE);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));g.drawString(s.enemy().name()+" — 64×64 / frame; anchor (32,60)",12,top-12);
            g.drawImage(s.image(),0,top,768,384,null);
            g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));
            for(int f=0;f<8;f++) {
                int x=f%4*192,y=top+f/4*192;g.setColor(new Color(101,119,135));g.drawRect(x,y,192,192);
                g.setColor(Color.LIGHT_GRAY);g.drawString(Integer.toString(f),x+5,y+16);
                g.setColor(new Color(90,215,175));g.drawLine(x+92,y+180,x+100,y+180);g.drawLine(x+96,y+176,x+96,y+184);
            }
        }
        g.dispose();return image;
    }

    private BufferedImage animation(int timeMs) {
        BufferedImage image=new BufferedImage(720,520,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(image);checker(g,720,520);
        for(int col=0;col<3;col++) {
            var sheet=sheets.get(col);var enemy=sheet.enemy();int x=col*240;
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,18));g.setColor(Color.WHITE);g.drawString(enemy.name(),x+12,26);
            g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,14));g.setColor(new Color(184,198,212));g.drawString(enemy.role()+" · Di chuyển ↔",x+12,49);
            draw(g,sheet.image(),timeMs/140%4,x+120,220,timeMs>=1120);
            int age=timeMs-300;int pose=0;String phase="Chờ";Color phaseColor=new Color(184,198,212);
            if(age>=0&&age<enemy.telegraphMs()) {
                pose=age*2/enemy.telegraphMs()+4;
                phase=String.format(Locale.ROOT,"Báo đòn %.2f s",enemy.telegraphMs()/1000.0);phaseColor=new Color(255,192,55);
            } else if(age>=enemy.telegraphMs()&&age<enemy.telegraphMs()+100) {
                pose=6;phase="Ra đòn";phaseColor=new Color(255,117,80);
            } else if(age>=enemy.telegraphMs()+100&&age<enemy.telegraphMs()+enemy.recoverMs()) {
                pose=7;phase=String.format(Locale.ROOT,"Hồi thế %.2f s",enemy.recoverMs()/1000.0);
            }
            g.setColor(phaseColor);g.drawString(phase,x+12,290);draw(g,sheet.image(),pose,x+120,480,false);
            g.setColor(new Color(81,101,119));g.drawLine(x+24,220,x+216,220);g.drawLine(x+24,480,x+216,480);
        }
        g.dispose();return image;
    }
    private static void draw(Graphics2D g,BufferedImage sheet,int frame,int x,int feet,boolean flip) {
        int sx=frame%4*64,sy=frame/4*64;
        g.drawImage(sheet,x-96,feet-180,x+96,feet+12,flip?sx+64:sx,sy,flip?sx:sx+64,sy+64,null);
    }
    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);return g;
    }
    private static void checker(Graphics2D g,int w,int h) {
        for(int y=0;y<h;y+=16)for(int x=0;x<w;x+=16){g.setColor(((x/16+y/16)&1)==0?new Color(37,46,60):new Color(43,54,70));g.fillRect(x,y,16,16);}
    }
}
