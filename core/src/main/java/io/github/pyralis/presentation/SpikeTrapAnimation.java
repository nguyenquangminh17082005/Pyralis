package io.github.pyralis.presentation;
import io.github.pyralis.controller.HazardStateView;
import io.github.pyralis.controller.HazardMovementConfig;

/** Frame selection uses only the simulation phase clock; pause therefore freezes the sprite. */
final class SpikeTrapAnimation {
    private SpikeTrapAnimation() {}
    static int frame(HazardStateView view) {
        float elapsed = Math.max(0, view.phaseDurationSeconds() - view.remainingSeconds());
        return switch (view.phase()) {
            case ACTIVE -> elapsed < .05f ? 1 : elapsed < .10f ? 2 : 3;
            case RECOVERING -> elapsed < HazardMovementConfig.SPIKE_RETRACT_SECONDS / 3 ? 2
                    : elapsed < 2 * HazardMovementConfig.SPIKE_RETRACT_SECONDS / 3 ? 1 : 0;
            default -> 0;
        };
    }
}
