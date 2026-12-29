package com.fu.pets.social.presentation.dto.response;

import java.time.LocalDateTime;

/**
 * REST response for a block.
 */
public record BlockResponse(
        Long id,
        String level,
        Long targetPetId,
        Long targetAccountId,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
