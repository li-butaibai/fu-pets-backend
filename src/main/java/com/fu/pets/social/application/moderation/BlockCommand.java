package com.fu.pets.social.application.moderation;

/**
 * Raw input for creating a block. {@code level} arrives as a string so the domain can map an invalid
 * value to a stable error code instead of failing at JSON deserialization.
 */
public record BlockCommand(
        String level,
        Long targetPetId,
        Long targetAccountId) {
}
