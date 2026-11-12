package io.github.pyralis.audio;

import com.badlogic.gdx.utils.JsonReader;
import java.util.*;

public final class AudioCatalog {
    public enum Scope { COMBAT, UI, PROGRESS }
    public record Cue(String id, String file, Scope scope, float seconds, float gain, int intervalMs, int maxVoices, int priority) {}
    private final Map<String, Cue> cues = new LinkedHashMap<>();
    private final AudioSettings defaults;
    private final String musicFile;
    private final float musicGain;
    public AudioCatalog(String source) {
        var root = new JsonReader().parse(source);
        if (root.getInt("schemaVersion") != 1) throw new IllegalArgumentException("Unknown audio schema");
        defaults = new AudioSettings(root.getFloat("masterDefault"), root.getFloat("sfxDefault"), root.getFloat("musicDefault"));
        musicFile = root.get("music").getString("file"); musicGain = root.get("music").getFloat("volume"); requireAsset(musicFile);
        for (var row : root.get("cues")) {
            String id = row.getString("id"); String category = row.getString("category");
            Scope scope = id.equals("boss-death") || category.equals("progress") ? Scope.PROGRESS
                    : category.equals("ui") ? Scope.UI : Scope.COMBAT;
            int priority = id.equals("boss-warning") || id.equals("player-hurt") ? 100 : scope == Scope.PROGRESS ? 90 : id.equals("hit") ? 10 : 30;
            var cue = new Cue(id, row.getString("file"), scope, row.getFloat("durationSeconds"), row.getFloat("volume"),
                    row.getInt("minIntervalMs"), row.getInt("maxVoices"), priority);
            requireAsset(cue.file());
            if (cue.seconds() <= 0 || cue.gain() < 0 || cue.gain() > 1 || cue.intervalMs() < 0 || cue.maxVoices() < 1
                    || row.getBoolean("loop") || cues.putIfAbsent(id, cue) != null) throw new IllegalArgumentException("Invalid cue: " + id);
        }
    }
    private static void requireAsset(String path) {
        if (!path.startsWith("audio/") || path.contains("..") || path.contains("\\")) throw new IllegalArgumentException("Invalid audio path");
    }
    public Cue cue(String id) { var cue = cues.get(id); if (cue == null) throw new IllegalArgumentException("Unknown cue: " + id); return cue; }
    public Collection<Cue> cues() { return List.copyOf(cues.values()); }
    public AudioSettings defaults() { return defaults; }
    public String musicFile() { return musicFile; }
    public float musicGain() { return musicGain; }
}
