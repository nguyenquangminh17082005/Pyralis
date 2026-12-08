package io.github.pyralis.audio;

/** Small device boundary, allowing voice-policy tests without a speaker/native audio context. */
public interface AudioOutput extends AutoCloseable {
    long play(String cue, float gain);
    void stop(String cue, long voice);
    void volume(String cue, long voice, float gain);
    void music(float gain, boolean playing);
    String status();
    default int loadedSounds() { return 0; }
    default boolean musicPlaying() { return false; }
    @Override void close();
}
