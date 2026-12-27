package com.fu.pets.social.moderation.adapter.in.web;

import com.fu.pets.social.moderation.application.BlockCommand;

/**
 * REST payload for creating a block. {@code level} is PET or ACCOUNT; PET requires {@code targetPetId},
 * ACCOUNT requires {@code targetAccountId}.
 */
public record BlockRequest(
        String level,
        Long targetPetId,
        Long targetAccountId) {

    public BlockCommand toCommand() {
        return new BlockCommand(level, targetPetId, targetAccountId);
    }
}
