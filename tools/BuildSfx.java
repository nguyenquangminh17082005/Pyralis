import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;

/** Produces lightweight effects, a listening reel and an event/mix manifest. */
public final class BuildSfx {
    public static void main(String[] args)throws Exception {
        var clips=new ArrayList<short[]>();var rows=new ArrayList<String>();int total=0,index=0;StringBuilder order=new StringBuilder("# Thứ tự bản nghe thử\n\nMỗi tiếng cách nhau 0,65 giây. Không có nhạc nền.\n\n");
        for(var cue:SfxCatalog.CUES) {
            short[] pcm=SfxCatalog.synth(cue).samples();RetroSynth.write(Path.of("assets/audio/sfx/"+cue.id()+".wav"),pcm);clips.add(pcm);
            int silence=(int)(.65*RetroSynth.RATE);order.append(String.format(Locale.ROOT,"%02d. %.2fs — %s (`%s`)\n",++index,total/(double)RetroSynth.RATE,cue.name(),cue.id()));total+=pcm.length+silence;
            rows.add(String.format(Locale.ROOT,"{\"id\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"file\":\"audio/sfx/%s.wav\",\"durationSeconds\":%.3f,\"volume\":%.2f,\"minIntervalMs\":%d,\"maxVoices\":%d,\"loop\":false}",cue.id(),cue.name(),cue.category(),cue.id(),cue.seconds(),cue.volume(),cue.minIntervalMs(),cue.maxVoices()));
        }
        short[] reel=new short[total];int offset=0;for(int n=0;n<clips.size();n++){short[] clip=clips.get(n);double volume=SfxCatalog.CUES.get(n).volume();for(int i=0;i<clip.length;i++)reel[offset+i]=(short)Math.round(clip[i]*volume);offset+=clip.length+(int)(.65*RetroSynth.RATE);}
        RetroSynth.write(Path.of("art/previews/sfx-reel.wav"),reel);Files.writeString(Path.of("art/previews/sfx-reel-order.md"),order,StandardCharsets.UTF_8);
        Files.createDirectories(Path.of("assets/data"));Files.writeString(Path.of("assets/data/audio.json"),"{\"schemaVersion\":1,\"sampleRate\":22050,\"channels\":1,\"bitsPerSample\":16,\"format\":\"PCM_WAV\",\"masterDefault\":0.8,\"sfxDefault\":0.8,\"musicDefault\":0.35,\"music\":{\"file\":\"audio/music/embers-loop.wav\",\"volume\":0.25,\"loop\":true},\"mixStatus\":\"initial-tune-in-game\",\"cues\":[\n"+String.join(",\n",rows)+"\n]}\n",StandardCharsets.UTF_8);
        System.out.println("Generated "+clips.size()+" PCM WAV effects; reel "+String.format(Locale.ROOT,"%.2f",total/(double)RetroSynth.RATE)+"s");
    }
}
