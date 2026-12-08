import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/** Offline PNG/GIF previews; this is not the in-game combat renderer. */
final class CombatEffectsPreview {
    private final Map<String, CombatEffectAssets.Sheet> sheets = new HashMap<>();
    private final BufferedImage fighter, mage;
    private final CombatEffectAssets.Sheet cyanHit;

    private CombatEffectsPreview(List<CombatEffectAssets.Sheet> input) throws IOException {
        for (var sheet : input) sheets.put(sheet.effect().id(), sheet);
        fighter = CombatEffectAssets.read(Path.of("assets/textures/characters/fighter.png"));
        mage = CombatEffectAssets.read(Path.of("assets/textures/characters/mage.png"));
        var hit = sheets.get("hit-flash");
        BufferedImage tinted = new BufferedImage(hit.image().getWidth(), hit.image().getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y=0; y<tinted.getHeight(); y++) for (int x=0; x<tinted.getWidth(); x++) {
            int p=hit.image().getRGB(x,y), brightness=p&255;
            if ((p>>>24)!=0) tinted.setRGB(x,y,0xff000000 | (brightness*107/255)<<16 | (brightness*243/255)<<8 | brightness*247/255);
        }
        cyanHit = new CombatEffectAssets.Sheet(hit.effect(), tinted);
    }

    static void write(List<CombatEffectAssets.Sheet> sheets) throws IOException {
        var preview = new CombatEffectsPreview(sheets);
        Path folder = Path.of("art/previews"); Files.createDirectories(folder);
        CombatEffectAssets.save(preview.contact(sheets),folder.resolve("combat-effects-frames.png"));
        preview.writeGif(folder.resolve("combat-effects-animation.gif"));
    }

    private BufferedImage contact(List<CombatEffectAssets.Sheet> source) {
        BufferedImage image=new BufferedImage(800,800,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(image); checker(g,800,800);
        for (int row=0; row<source.size(); row++) {
            var s=source.get(row); var e=s.effect(); int y=row*160;
            g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,16)); g.drawString(e.name(),12,y+28);
            g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));
            g.drawString(e.cell()+"×"+e.cell()+" · "+e.frames()+" frames",12,y+52);
            g.drawString(e.ms()+" ms/frame · "+(e.loop()?"Loop":"One shot"),12,y+74);
            int zoom=e.cell()==64?2:e.cell()==32?3:6;
            for (int f=0; f<e.frames(); f++) {
                int left=222+f*(e.cell()*zoom+8), top=y+15;
                g.setColor(new Color(77,93,110)); g.drawRect(left,top,e.cell()*zoom,e.cell()*zoom);
                draw(g,s,f,left+e.anchorX()*zoom,top+e.anchorY()*zoom,zoom);
                g.setColor(new Color(90,215,175)); int ax=left+e.anchorX()*zoom, ay=top+e.anchorY()*zoom;
                g.drawLine(ax-3,ay,ax+3,ay); g.drawLine(ax,ay-3,ax,ay+3);
            }
        }
        g.dispose(); return image;
    }

    private BufferedImage animation(int t) {
        BufferedImage image=new BufferedImage(640,560,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=graphics(image); checker(g,640,560);
        String[] ids={"slash-basic","ash-cleave","mage-bolt","primordial-flame"};
        for (int i=0;i<4;i++) {
            Graphics2D panel=(Graphics2D)g.create(i%2*320,i/2*240,320,240);
            scene(panel,ids[i],t); panel.dispose();
        }
        g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,16)); g.setColor(Color.WHITE);
        g.drawString("Trúng đòn: kiếm",14,510); g.drawString("Trúng đòn: phép",334,510);
        int hit=t%500/40;
        if (hit<3) { draw(g,sheets.get("hit-flash"),hit,215,523,3); draw(g,cyanHit,hit,535,523,3); }
        g.dispose(); return image;
    }

    private void scene(Graphics2D g,String id,int t) {
        var sheet=sheets.get(id); var effect=sheet.effect(); boolean caster=id.equals("mage-bolt")||id.equals("primordial-flame");
        boolean skill=id.equals("ash-cleave")||id.equals("primordial-flame"); int elapsed=t-180;
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,17)); g.setColor(Color.WHITE); g.drawString(effect.name(),12,26);
        int actionMs=caster?60:50, pose=elapsed>=0&&elapsed<actionMs*4?4+elapsed/actionMs:0;
        drawCharacter(g,caster?mage:fighter,pose,80,195);
        int target=caster?280:155;
        g.setColor(new Color(111,129,146)); g.fillRect(target-7,137,14,26); g.setColor(new Color(169,182,194)); g.fillRect(target-4,132,8,8);
        if (skill&&t<180) {
            g.setColor(caster?new Color(107,243,247,120):new Color(255,209,90,50));
            if (caster) g.drawLine(110,150,307,150);
            else g.fill(new Arc2D.Double(80-88,150-88,176,176,-45,90,Arc2D.PIE));
        }
        if (caster) projectile(g,sheet,t,skill?180:300,skill?12:10,target);
        else {
            int event=skill?180:280, f=(t-event)/effect.ms();
            if (t>=event&&f<effect.frames()) draw(g,sheet,f,skill?80:115,150,skill?2.2*40/effect.referenceRadius():1.35);
            drawImpact(g,t-event,target,150,false);
        }
    }

    private void projectile(Graphics2D g,CombatEffectAssets.Sheet sheet,int t,int start,int speed,int target) {
        int flightMs=(int)Math.round((target-114)/(speed*40.0)*1000), age=t-start;
        if (age>=0&&age<flightMs) {
            int frame=age/sheet.effect().ms()%sheet.effect().frames();
            draw(g,sheet,frame,114+(target-114)*age/(double)flightMs,150,sheet.effect().cell()==16?1.5:1.8);
        }
        drawImpact(g,age-flightMs,target,150,true);
    }
    private void drawImpact(Graphics2D g,int age,int x,int y,boolean cyan) {
        if (age>=0&&age<120) draw(g,cyan?cyanHit:sheets.get("hit-flash"),age/40,x,y,1.6);
    }
    private void drawCharacter(Graphics2D g,BufferedImage image,int f,int x,int feet) {
        g.drawImage(image,x-64,feet-120,x+64,feet+8,f%4*64,f/4*64,(f%4+1)*64,(f/4+1)*64,null);
    }
    private static void draw(Graphics2D g,CombatEffectAssets.Sheet sheet,int f,double x,double y,double scale) {
        var e=sheet.effect(); int left=(int)Math.round(x-e.anchorX()*scale), top=(int)Math.round(y-e.anchorY()*scale);
        int size=(int)Math.round(e.cell()*scale);
        g.drawImage(sheet.image(),left,top,left+size,top+size,f*e.cell(),0,(f+1)*e.cell(),e.cell(),null);
    }

    private void writeGif(Path path) throws IOException {
        ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream stream=ImageIO.createImageOutputStream(path.toFile())) {
            writer.setOutput(stream); writer.prepareWriteSequence(null);
            for (int t=0;t<1400;t+=20) {
                BufferedImage frame=animation(t);
                IIOMetadata meta=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame),null);
                IIOMetadataNode root=(IIOMetadataNode)meta.getAsTree("javax_imageio_gif_image_1.0");
                IIOMetadataNode control=node(root,"GraphicControlExtension");
                control.setAttribute("disposalMethod","doNotDispose"); control.setAttribute("userInputFlag","FALSE");
                control.setAttribute("transparentColorFlag","FALSE"); control.setAttribute("delayTime","2"); control.setAttribute("transparentColorIndex","0");
                if (t==0) {
                    IIOMetadataNode ext=new IIOMetadataNode("ApplicationExtension");
                    ext.setAttribute("applicationID","NETSCAPE"); ext.setAttribute("authenticationCode","2.0"); ext.setUserObject(new byte[]{1,0,0});
                    node(root,"ApplicationExtensions").appendChild(ext);
                }
                meta.setFromTree("javax_imageio_gif_image_1.0",root); writer.writeToSequence(new IIOImage(frame,null,meta),null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
    private static IIOMetadataNode node(IIOMetadataNode root,String name) {
        for (int i=0;i<root.getLength();i++) if(root.item(i).getNodeName().equals(name)) return (IIOMetadataNode)root.item(i);
        var child=new IIOMetadataNode(name); root.appendChild(child); return child;
    }
    private static Graphics2D graphics(BufferedImage image) {
        Graphics2D g=image.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR); return g;
    }
    private static void checker(Graphics2D g,int w,int h) {
        for (int y=0;y<h;y+=16) for (int x=0;x<w;x+=16) {
            g.setColor(((x/16+y/16)&1)==0?new Color(37,46,60):new Color(43,54,70)); g.fillRect(x,y,16,16);
        }
    }
}
