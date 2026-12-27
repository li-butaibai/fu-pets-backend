package com.fu.pets.social.moderation.application.port.in;

import com.fu.pets.social.moderation.application.BlockCommand;
import com.fu.pets.social.moderation.application.BlockView;

/**
 * Inbound port for the block management flows: create a pet-level or account-level block, and revoke
 * an existing block. The blocker is always the current account.
 */
public interface BlockUseCase {

    BlockView createBlock(Long blockerId, BlockCommand command);

    void revokeBlock(Long blockerId, Long blockId);
}
