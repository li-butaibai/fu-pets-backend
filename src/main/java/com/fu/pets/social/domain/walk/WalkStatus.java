package com.fu.pets.social.domain.walk;

/**
 * Lifecycle state of a walk invitation (7 states). Terminal states are FULFILLED / NO_SHOW /
 * CANCELLED / EXPIRED.
 */
public enum WalkStatus {
    RECRUITING,
    PENDING_CONFIRM,
    SUCCESS,
    FULFILLED,
    NO_SHOW,
    CANCELLED,
    EXPIRED,
    OFFLINE
}
