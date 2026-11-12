import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/** Offline retro timbres, rendered to mono PCM WAV using standard Java Sound. */
final class RetroSynth {
    static final int RATE=22050;
    private final double[] data;
    RetroSynth(double seconds){data=new double[(int)Math.round(seconds*RATE)];}
    void tone(double start,double duration,double from,double to,double gain,double decay,String shape) {
        int offset=(int)(start*RATE),length=(int)(duration*RATE);
        for(int i=0;i<length&&i+offset<data.length;i++) {
            double t=i/(double)RATE,p=2*Math.PI*(from*t+(to-from)*t*t/(2*duration));
            double wave=switch(shape){case "square"->(Math.sin(p)+Math.sin(3*p)/3+Math.sin(5*p)/5)/1.54;case "triangle"->Math.asin(Math.sin(p))*2/Math.PI;default->Math.sin(p);};
            data[i+offset]+=wave*gain*envelope(t,duration,decay);
        }
    }
    void noise(double start,double duration,double gain,double decay,double cutoff,long seed) {
        Random rng=new Random(seed);int offset=(int)(start*RATE),length=(int)(duration*RATE);double state=0;
        double alpha=1-Math.exp(-2*Math.PI*cutoff/RATE);
        for(int i=0;i<length&&i+offset<data.length;i++) {
            double t=i/(double)RATE;state+=alpha*(rng.nextDouble()*2-1-state);
            data[i+offset]+=state*gain*envelope(t,duration,decay);
        }
    }
    void bell(double start,double freq,double duration,double gain) {
        tone(start,duration,freq,freq,gain,3.5,"sine");
        tone(start,duration*.7,freq*2.76,freq*2.76,gain*.23,5,"sine");
        tone(start,duration*.4,freq*4.07,freq*4.07,gain*.10,7,"sine");
    }
    void notes(double start,double spacing,double duration,double gain,int... midi) {
        for(int i=0;i<midi.length;i++){double f=440*Math.pow(2,(midi[i]-69)/12.0);bell(start+i*spacing,f,duration,gain);}
    }
    private static double envelope(double t,double duration,double decay) {
        double attack=Math.min(1,t/.006),release=Math.min(1,Math.max(0,(duration-t)/.018));
        return attack*release*Math.exp(-decay*t/duration);
    }
    short[] samples() {
        double mean=0;for(double v:data)mean+=v;mean/=data.length;
        double peak=0;for(double v:data)peak=Math.max(peak,Math.abs(v-mean));
        double scale=peak==0?0:.68/peak;short[] out=new short[data.length];
        for(int i=0;i<out.length;i++){
            double fade=Math.min(1,Math.min(i/110.0,(out.length-1-i)/220.0));
            out[i]=(short)Math.round((data[i]-mean)*scale*Math.max(0,fade)*32767);
        }
        return out;
    }
    static void write(Path path,short[] samples)throws Exception {
        Files.createDirectories(path.getParent());byte[] bytes=new byte[samples.length*2];
        for(int i=0;i<samples.length;i++){bytes[i*2]=(byte)samples[i];bytes[i*2+1]=(byte)(samples[i]>>8);}
        AudioFormat format=new AudioFormat(RATE,16,1,true,false);
        try(var stream=new AudioInputStream(new ByteArrayInputStream(bytes),format,samples.length)){AudioSystem.write(stream,AudioFileFormat.Type.WAVE,path.toFile());}
    }
}
