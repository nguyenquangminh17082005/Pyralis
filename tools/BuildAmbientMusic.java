import java.nio.file.Path;

/** Original 16-second Am–F–C–G retro ambience; no recordings or outside melody. */
public final class BuildAmbientMusic {
    public static void main(String[] args) throws Exception {
        RetroSynth synth = new RetroSynth(16);
        int[][] chords = {{45,52,57,60},{41,48,53,57},{48,55,60,64},{43,50,55,59}};
        for (int bar = 0; bar < 4; bar++) {
            for (int note : chords[bar]) {
                double frequency = 440 * Math.pow(2, (note - 69) / 12.0);
                synth.tone(bar * 4, 3.95, frequency, frequency, .07, 1.6, "sine");
            }
            for (int step = 0; step < 8; step++) {
                int note = chords[bar][step % 4] + 12;
                double frequency = 440 * Math.pow(2, (note - 69) / 12.0);
                synth.bell(bar * 4 + step * .5, frequency, .46, .055);
            }
        }
        short[] samples = synth.samples();
        RetroSynth.write(Path.of("assets/audio/music/embers-loop.wav"), samples);
        System.out.println("Original loop: 16s, mono PCM16/22050Hz, " + samples.length + " frames; endpoints " + samples[0] + "/" + samples[samples.length-1]);
    }
}
