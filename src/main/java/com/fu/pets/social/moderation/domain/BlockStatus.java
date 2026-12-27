package com.fu.pets.social.moderation.domain;

/**
 * Lifecycle state of a block. ACTIVE blocks the interaction, REVOKED restores it.
 */
public enum BlockStatus {
    ACTIVE,
    REVOKED
}
