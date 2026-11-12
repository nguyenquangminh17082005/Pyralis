package io.github.pyralis.audio;

public record AudioSettings(float master, float sfx, float music) {
    public AudioSettings {
        for (float value : new float[]{master, sfx, music})
            if (!Float.isFinite(value) || value < 0 || value > 1) throw new IllegalArgumentException("Volume must be 0..1");
    }
}
