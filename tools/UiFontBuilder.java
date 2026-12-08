import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import javax.imageio.ImageIO;

/** Exports two BMFont sizes with the complete precomposed Vietnamese alphabet. */
final class UiFontBuilder {
    public static void main(String[] args)throws Exception { build(); }
    static final Path SOURCE=Path.of("art/source/ui/fonts/NotoSans.ttf");
    static final String VIETNAMESE="ÀÁẠẢÃÂẦẤẬẨẪĂẰẮẶẲẴÈÉẸẺẼÊỀẾỆỂỄÌÍỊỈĨÒÓỌỎÕÔỒỐỘỔỖƠỜỚỢỞỠÙÚỤỦŨƯỪỨỰỬỮỲÝỴỶỸĐàáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ";
    static void build()throws Exception {
        Font font=Font.createFont(Font.TRUETYPE_FONT,SOURCE.toFile());
        for(char c:VIETNAMESE.toCharArray())if(!font.canDisplay(c))throw new IllegalStateException("Missing Vietnamese glyph: "+c);
        export(font,16);export(font,20);Path target=Path.of("assets/ui/fonts/OFL-NotoSans.txt");
        Files.copy(Path.of("art/source/ui/fonts/OFL.txt"),target,StandardCopyOption.REPLACE_EXISTING);
    }
    private static void export(Font base,int size)throws Exception {
        Font font=base.deriveFont((float)size);TreeSet<Character> chars=new TreeSet<>();
        for(char c=32;c<127;c++)chars.add(c);for(char c:(VIETNAMESE+"·×°→–—…“”‘’≤≥").toCharArray())if(font.canDisplay(c))chars.add(c);
        BufferedImage page=new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB);Graphics2D g=page.createGraphics();g.setFont(font);g.setColor(Color.WHITE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);FontMetrics fm=g.getFontMetrics();
        int x=2,y=2,rowHeight=0;List<String> glyphs=new ArrayList<>();
        for(char c:chars) {
            GlyphVector vector=font.createGlyphVector(g.getFontRenderContext(),new char[]{c});Rectangle b=vector.getPixelBounds(g.getFontRenderContext(),0,0);
            if(x+b.width+2>512){x=2;y+=rowHeight+2;rowHeight=0;}if(y+b.height+2>512)throw new IllegalStateException("Font page overflow");
            if(b.width>0&&b.height>0)g.drawGlyphVector(vector,x-b.x,y-b.y);
            glyphs.add("char id="+(int)c+" x="+x+" y="+y+" width="+b.width+" height="+b.height+" xoffset="+b.x+" yoffset="+(fm.getAscent()+b.y)+" xadvance="+fm.charWidth(c)+" page=0 chnl=15");
            x+=Math.max(1,b.width)+2;rowHeight=Math.max(rowHeight,b.height);
        }
        int h=1;while(h<y+rowHeight+2)h*=2;g.dispose();BufferedImage cropped=page.getSubimage(0,0,512,h);
        Path dir=Path.of("assets/ui/fonts");Files.createDirectories(dir);String name="ui"+size;
        ImageIO.write(cropped,"png",dir.resolve(name+".png").toFile());
        String data="info face=\"Noto Sans\" size="+size+" bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1\n"
            +"common lineHeight="+fm.getHeight()+" base="+fm.getAscent()+" scaleW=512 scaleH="+h+" pages=1 packed=0\n"
            +"page id=0 file=\""+name+".png\"\nchars count="+glyphs.size()+"\n"+String.join("\n",glyphs)+"\nkernings count=0\n";
        Files.writeString(dir.resolve(name+".fnt"),data,StandardCharsets.UTF_8);System.out.println(name+": "+glyphs.size()+" glyphs, 512x"+h);
    }
}
