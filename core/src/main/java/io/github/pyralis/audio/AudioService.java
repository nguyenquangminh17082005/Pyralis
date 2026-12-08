package io.github.pyralis.audio;

import java.util.*;
import java.util.function.DoubleSupplier;

/** Monotonic presentation clock: throttling never depends on paused gameplay time. */
public final class AudioService implements AutoCloseable {
    private record Voice(AudioCatalog.Cue cue, long id, double until) {}
    private final AudioCatalog catalog;
    private final AudioOutput output;
    private final DoubleSupplier clock;
    private final List<Voice> voices = new ArrayList<>();
    private final Map<String, Double> lastPlayed = new HashMap<>();
    private final Set<String> seen = new LinkedHashSet<>();
    private AudioSettings settings;
    private boolean blocked = true, focused = true, closed;
    private long uiSequence, accepted;
    public AudioService(AudioCatalog catalog, AudioOutput output, AudioSettings settings, DoubleSupplier clock) {
        this.catalog = catalog; this.output = output; this.settings = settings; this.clock = clock; updateMusic();
    }
    public boolean ui(String cue) { return event("ui:" + ++uiSequence, cue); }
    public boolean event(String eventId, String cueId) {
        var cue = catalog.cue(cueId); double now = clock.getAsDouble(); expire(now);
        if (closed || !seen.add(eventId)) return false;
        // Bounded, scene-scoped event history; callers use stable room/event IDs.
        if (seen.size() > 4096) seen.remove(seen.iterator().next());
        if (!focused || (blocked && cue.scope() == AudioCatalog.Scope.COMBAT) || settings.master() * settings.sfx() == 0) return false;
        if (now - lastPlayed.getOrDefault(cueId, Double.NEGATIVE_INFINITY) < cue.intervalMs() / 1000.0) return false;
        if (voices.stream().filter(v -> v.cue().id().equals(cueId)).count() >= cue.maxVoices()) return false;
        var pool = voices.stream().filter(v -> cue.scope() != AudioCatalog.Scope.COMBAT || v.cue().scope() == AudioCatalog.Scope.COMBAT).toList();
        int limit = cue.scope() == AudioCatalog.Scope.COMBAT ? 8 : 16;
        if (pool.size() >= limit) {
            var victim = pool.stream().min(Comparator.comparingInt(v -> v.cue().priority())).orElseThrow();
            if (victim.cue().priority() >= cue.priority()) return false;
            stop(victim);
        }
        if (voices.size() >= 16) {
            var victim = voices.stream().min(Comparator.comparingInt(v -> v.cue().priority())).orElseThrow();
            if (victim.cue().priority() >= cue.priority()) return false;
            stop(victim);
        }
        long voice = output.play(cueId, gain(cue));
        if (voice < 0) return false;
        voices.add(new Voice(cue, voice, now + cue.seconds())); lastPlayed.put(cueId, now); accepted++;
        return true;
    }
    private float gain(AudioCatalog.Cue cue) { return settings.master() * settings.sfx() * cue.gain(); }
    private void stop(Voice voice) { output.stop(voice.cue().id(), voice.id()); voices.remove(voice); }
    private void expire(double now) { voices.removeIf(v -> now >= v.until()); }
    public void update() { if (!closed) expire(clock.getAsDouble()); }
    public void setSettings(AudioSettings value) {
        settings = value;
        if (value.master() * value.sfx() == 0) stopAll();
        else for (var voice : voices) output.volume(voice.cue().id(), voice.id(), gain(voice.cue()));
        updateMusic();
    }
    public int loadedSounds() { return output.loadedSounds(); }
    public boolean musicPlaying() { return output.musicPlaying(); }
    public AudioSettings settings() { return settings; }
    public String status() { return output.status(); }
    public void setCombatBlocked(boolean value) {
        blocked = value;
        if (value) for (var voice : List.copyOf(voices)) if (voice.cue().scope() == AudioCatalog.Scope.COMBAT) stop(voice);
    }
    public void focus(boolean value) { focused = value; if (!value) stopAll(); updateMusic(); }
    public void newScene() { stopAll(); seen.clear(); lastPlayed.clear(); blocked = true; }
    public void stopAll() { for (var voice : List.copyOf(voices)) stop(voice); }
    private void updateMusic() { if (!closed) output.music(settings.master() * settings.music() * catalog.musicGain(), focused && settings.master() * settings.music() > 0); }
    public int activeVoices() { update(); return voices.size(); }
    public long acceptedEvents() { return accepted; }
    @Override public void close() { if (closed) return; stopAll(); output.music(0, false); output.close(); closed = true; }
}
