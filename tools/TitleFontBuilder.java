import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.TreeSet;
import javax.imageio.ImageIO;

/** Exports original title-only bitmap fonts, no external typeface. */
final class TitleFontBuilder {
    static void build()throws Exception {
        export("title32",32,3);export("title48",48,4);
        Path source=Path.of("art/source/fonts");Files.createDirectories(source);
        var lines=new ArrayList<String>();for(var e:TitleGlyphs.BASE.entrySet())lines.add("\""+(int)e.getKey()+"\":\""+e.getValue()+"\"");
        Files.writeString(source.resolve("pyralis-title-glyphs.json"),"{\"name\":\"Pyralis Ember\",\"logicalCell\":[7,14],\"uppercaseDisplay\":true,\"basePatternsByCodepoint\":{\n"+String.join(",\n",lines)+"\n}}\n",StandardCharsets.UTF_8);
    }
    private static void export(String name,int size,int scale)throws Exception {
        TreeSet<Character> chars=new TreeSet<>();for(char c=32;c<127;c++)chars.add(c);
        for(char c:(UiFontBuilder.VIETNAMESE+"·×–—…“”‘’≤≥").toCharArray())chars.add(c);
        int width=512,cellW=7*scale,cellH=14*scale,x=2,y=2,row=0;
        BufferedImage page=new BufferedImage(width,2048,BufferedImage.TYPE_INT_ARGB);var glyphs=new ArrayList<String>();
        for(char c:chars) {
            if(x+cellW+2>width){x=2;y+=row+2;row=0;}
            boolean[][] pixels=TitleGlyphs.pixels(c);boolean space=c==' ';
            for(int gy=0;gy<14;gy++)for(int gx=0;gx<7;gx++)if(pixels[gy][gx])for(int sy=0;sy<scale;sy++)for(int sx=0;sx<scale;sx++)page.setRGB(x+gx*scale+sx,y+gy*scale+sy,0xffffffff);
            glyphs.add("char id="+(int)c+" x="+x+" y="+y+" width="+(space?0:cellW)+" height="+(space?0:cellH)+" xoffset=0 yoffset=0 xadvance="+(space?4*scale:8*scale)+" page=0 chnl=15");
            x+=cellW+2;row=Math.max(row,cellH);
        }
        int height=1;while(height<y+row+2)height*=2;if(height>2048)throw new IllegalStateException("Title font page overflow");
        Path dir=Path.of("assets/ui/fonts");Files.createDirectories(dir);ImageIO.write(page.getSubimage(0,0,width,height),"png",dir.resolve(name+".png").toFile());
        String data="info face=\"Pyralis Ember\" size="+size+" bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=0 aa=1 padding=0,0,0,0 spacing=1,1\n"
            +"common lineHeight="+(16*scale)+" base="+(12*scale)+" scaleW="+width+" scaleH="+height+" pages=1 packed=0\n"
            +"page id=0 file=\""+name+".png\"\nchars count="+glyphs.size()+"\n"+String.join("\n",glyphs)+"\nkernings count=0\n";
        Files.writeString(dir.resolve(name+".fnt"),data,StandardCharsets.UTF_8);System.out.println(name+": "+chars.size()+" glyphs, "+width+"x"+height);
    }
}
