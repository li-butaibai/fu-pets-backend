package com.fu.pets.social.pet.domain;

/**
 * Lifecycle state of a pet. DELETED is terminal (never reverted); OFFLINE is set by moderation
 * (report handling) and hides the pet from the public side while the owner / admin can still see it.
 */
public enum PetStatus {
    NORMAL,
    DELETED,
    OFFLINE
}
