import java.nio.file.Path;
/** Original deterministic metal snap, no external samples. */
public final class SpikeTrapSound {
    public static void main(String[] args) throws Exception {
        var cue = SfxCatalog.CUES.stream().filter(c -> c.id().equals("spike-activate")).findFirst().orElseThrow();
        RetroSynth.write(Path.of("assets/audio/sfx/spike-activate.wav"), SfxCatalog.synth(cue).samples());
    }
}
