package io.github.pyralis.presentation;

import io.github.pyralis.world.WorldPoint;

/** Only publish after the authoritative reward transaction accepts a death. */
public record RewardVisualEvent(String id, Currency currency, int amount, WorldPoint origin) {
    public enum Currency { GOLD, SOUL }
    public RewardVisualEvent {
        if (id == null || id.isBlank() || amount <= 0 || origin == null || currency == null)
            throw new IllegalArgumentException("Invalid reward visual event");
    }
}
