import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;
import javax.sound.sampled.AudioSystem;

/** Checks real BMFont loading, Vietnamese glyph identity and PCM signal integrity. */
final class CheckTitleAudio {
    static void verify(Skin skin)throws Exception {
        for(String name:new String[]{"title-font","hero-font"})for(char c:UiFontBuilder.VIETNAMESE.toCharArray())
            require(skin.getFont(name).getData().hasGlyph(c),"Missing title glyph: "+c);
        var unique=new java.util.HashSet<String>();
        for(char c:("ABCDEFGHIJKLMNOPQRSTUVWXYZĐ"+UiFontBuilder.VIETNAMESE.toUpperCase(Locale.ROOT)).toCharArray()) {
            String pattern=java.util.Arrays.deepToString(TitleGlyphs.pixels(c));
            if(unique.contains(pattern))continue;unique.add(pattern);
            require(!pattern.equals(java.util.Arrays.deepToString(TitleGlyphs.pixels('?'))),"Fallback glyph: "+c);
        }
        // Marks that differ only by tone must keep distinct pixel patterns.
        for(String family:new String[]{"AÀÁẠẢÃÂẦẤẬẨẪĂẰẮẶẲẴ","EÈÉẸẺẼÊỀẾỆỂỄ","IÌÍỊỈĨ","OÒÓỌỎÕÔỒỐỘỔỖƠỜỚỢỞỠ","UÙÚỤỦŨƯỪỨỰỬỮ","YỲÝỴỶỸ"}) {
            var seen=new java.util.HashSet<String>();for(char c:family.toCharArray())require(seen.add(java.util.Arrays.deepToString(TitleGlyphs.pixels(c))),"Duplicate accented glyph: "+c);
        }
        var rows=new ArrayList<String>();rows.add("id,seconds,peak,rms,bytes");long bytes=0;
        for(var cue:SfxCatalog.CUES) {
            Path file=Path.of("assets/audio/sfx/"+cue.id()+".wav");
            try(var stream=AudioSystem.getAudioInputStream(file.toFile())) {
                var f=stream.getFormat();require(f.getChannels()==1&&f.getSampleRate()==22050&&f.getSampleSizeInBits()==16&&!f.isBigEndian(),"Unexpected WAV format: "+cue.id());
                byte[] pcm=stream.readAllBytes();double peak=0,squares=0;
                for(int i=0;i<pcm.length;i+=2){short raw=(short)((pcm[i]&255)|(pcm[i+1]<<8));double v=raw/32768.0;peak=Math.max(peak,Math.abs(v));squares+=v*v;}
                double seconds=pcm.length/2.0/22050,rms=Math.sqrt(squares/(pcm.length/2));
                require(Math.abs(seconds-cue.seconds())<.001,"Duration mismatch");require(peak>.02&&peak<.70&&rms>.001,"Silent or clipping effect: "+cue.id());
                require(pcm[0]==0&&pcm[1]==0&&pcm[pcm.length-1]==0&&pcm[pcm.length-2]==0,"Missing edge fade");
                long size=Files.size(file);bytes+=size;rows.add(String.format(Locale.ROOT,"%s,%.3f,%.4f,%.4f,%d",cue.id(),seconds,peak,rms,size));
            }
        }
        Files.writeString(Path.of("art/previews/sfx-validation.csv"),String.join("\n",rows)+"\n",StandardCharsets.UTF_8);
        System.out.println("Title glyphs and "+SfxCatalog.CUES.size()+" WAV effects passed; runtime SFX bytes: "+bytes);
    }
    private static void require(boolean valid,String message){if(!valid)throw new IllegalStateException(message);}
}
