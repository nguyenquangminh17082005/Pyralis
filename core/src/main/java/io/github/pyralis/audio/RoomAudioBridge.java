package io.github.pyralis.audio;

import io.github.pyralis.progression.*;

/** Reads accepted D outcomes/current B vitals; does not infer attacks from animation/clicks. */
public final class RoomAudioBridge {
    private final RoomPlaySession session;
    private final AudioService audio;
    private int lastHp;
    private long hurtSequence;
    public RoomAudioBridge(RoomPlaySession session, AudioService audio) {
        this.session = session; this.audio = audio; lastHp = session.player().getVitals().getHp();
    }
    public void update() {
        int hp = session.player().getVitals().getHp();
        if (hp > 0 && hp < lastHp) audio.event(id("hurt:" + ++hurtSequence), "player-hurt");
        lastHp = hp;
        if (session.portals().getActivePortalHandle() != null) audio.event(id("portal"), "portal-open");
    }
    public void reward(RoomSession.RewardEvent event) {
        if (event.entityId() == 0) return;
        var enemy = session.enemies().stream().filter(e -> e.getId() == event.entityId()).findFirst();
        enemy.ifPresent(e -> audio.event(event.id() + ":death", e.getRole() == io.github.pyralis.model.EnemyRole.BOSS ? "boss-death" : "enemy-death"));
    }
    public boolean accept(CombatAudioEvent event, boolean blocked) {
        if (blocked || session.room().getState() != RoomState.ACTIVE || !session.room().getRoomInstanceId().equals(event.roomInstanceId())) return false;
        return audio.event(id("combat:" + event.eventId()), event.kind().cue());
    }
    /** E5.1: Phát cue cảnh báo bẫy đúng 1 lần/lượt thay vì mỗi frame. */
    public void hazardWarning(String hazardId, int cycleNumber) {
        if (session.room().getState() != RoomState.ACTIVE) return;
        audio.event(id("hazard:" + hazardId + ":" + cycleNumber + ":warn"), "boss-warning");
    }

    /** E5.1: Phát cue nổ/tác động bẫy đúng 1 lần/lượt. */
    public void hazardActive(String hazardId, int cycleNumber) {
        if (session.room().getState() != RoomState.ACTIVE) return;
        audio.event(id("hazard:" + hazardId + ":" + cycleNumber + ":active"), "primordial-flame");
    }
    public void outcome(boolean victory) { audio.event(id(victory ? "victory" : "defeat"), victory ? "victory" : "defeat"); }
    private String id(String event) { return session.room().getRoomInstanceId() + ":" + event; }
}
