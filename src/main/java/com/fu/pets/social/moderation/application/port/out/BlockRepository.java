package com.fu.pets.social.moderation.application.port.out;

import com.fu.pets.social.moderation.domain.Block;

import java.util.Optional;

/**
 * Outbound port for the block aggregate.
 */
public interface BlockRepository {

    Block save(Block block);

    Block update(Block block);

    Optional<Block> findById(Long id);

    /**
     * Whether an ACTIVE block exists from {@code blockerId} against the given pet id or account id.
     * Either target may be {@code null} (that branch is simply not matched).
     */
    boolean existsActiveBlock(Long blockerId, Long targetPetId, Long targetAccountId);
}
