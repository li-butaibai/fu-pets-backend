package com.fu.pets.social.application.moderation.port.in;

import com.fu.pets.social.application.moderation.BlockCommand;
import com.fu.pets.social.application.moderation.BlockView;

/**
 * Inbound port for the block management flows: create a pet-level or account-level block, and revoke
 * an existing block. The blocker is always the current account.
 */
public interface BlockUseCase {

    BlockView createBlock(Long blockerId, BlockCommand command);

    void revokeBlock(Long blockerId, Long blockId);
}
