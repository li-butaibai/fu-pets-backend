package com.fu.pets.social.presentation;

import com.fu.pets.social.application.moderation.BlockView;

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

    public static BlockResponse from(BlockView view) {
        return new BlockResponse(
                view.id(),
                view.level(),
                view.targetPetId(),
                view.targetAccountId(),
                view.status(),
                view.createdAt(),
                view.updatedAt());
    }
}
