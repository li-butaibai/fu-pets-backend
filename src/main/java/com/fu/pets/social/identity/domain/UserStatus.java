package com.fu.pets.social.identity.domain;

/**
 * Lifecycle state of a user account. SOFT_DELETED is terminal (never reverted).
 */
public enum UserStatus {
    ENABLED,
    DISABLED,
    SOFT_DELETED
}
