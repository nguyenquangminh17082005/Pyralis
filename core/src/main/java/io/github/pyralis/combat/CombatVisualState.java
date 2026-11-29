package io.github.pyralis.combat;

import java.util.ArrayList;
import java.util.List;

/** Bounded read-only presentation snapshots. The combat clock also freezes their age. */
public final class CombatVisualState {
    public record Pose(String animation, float startedAt, float duration) {
        public float age(float now) { return Math.max(0, now - startedAt); }
    }
    public record Impact(float x, float y, float startedAt) {}
    private Pose pose;
    private final List<Impact> impacts = new ArrayList<>();
    void action(String animation, float now, float duration) { pose = new Pose(animation, now, duration); }
    void hit(float x, float y, float now) {
        if (impacts.size() == 64) impacts.removeFirst();
        impacts.add(new Impact(x, y, now));
    }
    void update(float now) {
        if (pose != null && pose.age(now) >= pose.duration()) pose = null;
        impacts.removeIf(hit -> now - hit.startedAt() >= .12f);
    }
    void cancelAction() { pose = null; }
    void clear() { pose = null; impacts.clear(); }
    public Pose pose() { return pose; }
    public List<Impact> impacts() { return List.copyOf(impacts); }
}
