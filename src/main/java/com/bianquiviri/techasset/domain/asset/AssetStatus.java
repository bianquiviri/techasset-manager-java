package com.bianquiviri.techasset.domain.asset;

/**
 * Lifecycle states for a managed asset.
 * Transition rules are enforced by {@link Asset}.
 */
public enum AssetStatus {
    AVAILABLE,
    ASSIGNED,
    IN_MAINTENANCE,
    RETIRED;

    public boolean canTransitionTo(AssetStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case AVAILABLE -> target == ASSIGNED || target == IN_MAINTENANCE || target == RETIRED;
            case ASSIGNED -> target == AVAILABLE || target == IN_MAINTENANCE || target == RETIRED;
            case IN_MAINTENANCE -> target == AVAILABLE || target == RETIRED;
            case RETIRED -> false;
        };
    }
}
