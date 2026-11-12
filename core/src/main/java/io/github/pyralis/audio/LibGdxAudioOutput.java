package io.github.pyralis.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import java.nio.file.Path;
import java.util.*;

/** Loads each short sound once and streams one loop with Music. */
public final class LibGdxAudioOutput implements AudioOutput {
    private final Map<String, Sound> sounds = new LinkedHashMap<>();
    private Music music;
    private boolean closed;
    private String status = "";
    public LibGdxAudioOutput(Path assets, AudioCatalog catalog) {
        try {
            for (var cue : catalog.cues()) sounds.put(cue.id(), Gdx.audio.newSound(Gdx.files.absolute(assets.resolve(cue.file()).toString())));
            music = Gdx.audio.newMusic(Gdx.files.absolute(assets.resolve(catalog.musicFile()).toString()));
            music.setLooping(true);
        } catch (RuntimeException error) {
            sounds.values().forEach(Sound::dispose); sounds.clear(); if (music != null) { music.dispose(); music = null; }
            status = "Âm thanh hiện chưa khả dụng trên thiết bị này.";
            Gdx.app.error("Audio", "Audio device/assets unavailable", error);
        }
    }
    @Override public long play(String cue, float gain) { return !closed && sounds.containsKey(cue) ? sounds.get(cue).play(gain) : -1; }
    @Override public void stop(String cue, long voice) { if (!closed && sounds.containsKey(cue)) sounds.get(cue).stop(voice); }
    @Override public void volume(String cue, long voice, float gain) { if (!closed && sounds.containsKey(cue)) sounds.get(cue).setVolume(voice, gain); }
    @Override public void music(float gain, boolean playing) {
        if (closed || music == null) return;
        music.setVolume(gain);
        if (playing && !music.isPlaying()) music.play();
        else if (!playing && music.isPlaying()) music.pause();
    }
    @Override public String status() { return status; }
    public int loadedSounds() { return sounds.size(); }
    public boolean musicPlaying() { return music != null && music.isPlaying(); }
    @Override public void close() {
        if (closed) return;
        sounds.values().forEach(Sound::dispose); sounds.clear();
        if (music != null) { music.dispose(); music = null; } closed = true;
    }
}
