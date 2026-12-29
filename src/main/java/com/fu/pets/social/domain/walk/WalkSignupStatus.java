package com.fu.pets.social.domain.walk;

/**
 * Lifecycle state of a walk signup: SIGNED (applied), CONFIRMED (initiator accepted) and WITHDRAWN
 * (participant withdrew; may sign up again).
 */
public enum WalkSignupStatus {
    SIGNED,
    CONFIRMED,
    WITHDRAWN
}
