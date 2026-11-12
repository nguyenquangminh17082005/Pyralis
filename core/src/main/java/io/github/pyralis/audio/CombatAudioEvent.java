package io.github.pyralis.audio;

/** Emit only after an authoritative attack/spawn/hit/telegraph has been accepted. */
public record CombatAudioEvent(String roomInstanceId, String eventId, Kind kind) {
    public enum Kind {
        SWORD_SWING("sword-swing"), ASH_CLEAVE("ash-cleave"), MAGE_BOLT("mage-bolt"),
        PRIMORDIAL_FLAME("primordial-flame"), HIT("hit"), DASH("dash"),
        ENEMY_SHOT("enemy-shot"), BOSS_WARNING("boss-warning");
        private final String cue;
        Kind(String cue) { this.cue = cue; }
        public String cue() { return cue; }
    }
    public CombatAudioEvent {
        if (roomInstanceId == null || eventId == null || eventId.isBlank() || kind == null) throw new IllegalArgumentException("Invalid combat audio event");
    }
}
