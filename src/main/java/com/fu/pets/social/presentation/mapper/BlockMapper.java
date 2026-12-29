package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.moderation.BlockView;
import com.fu.pets.social.presentation.dto.response.BlockResponse;

/**
 * Maps the block read model to its REST response DTO. Stateless utility.
 */
public final class BlockMapper {

    private BlockMapper() {
    }

    public static BlockResponse toResponse(BlockView view) {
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
