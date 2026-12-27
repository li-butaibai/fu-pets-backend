package com.fu.pets.social.moderation.application;

import java.time.LocalDateTime;

/**
 * Read model for a block.
 */
public record BlockView(
        Long id,
        String level,
        Long targetPetId,
        Long targetAccountId,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
