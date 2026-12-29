package com.fu.pets.social.application.moderation.service;

import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.BlockCommand;
import com.fu.pets.social.application.moderation.BlockView;
import com.fu.pets.social.application.moderation.port.in.BlockGuard;
import com.fu.pets.social.application.moderation.port.in.BlockUseCase;
import com.fu.pets.social.application.moderation.port.out.BlockRepository;
import com.fu.pets.social.domain.moderation.Block;
import com.fu.pets.social.domain.moderation.BlockLevel;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Block flows: create a pet-level or account-level block, revoke an existing block, and answer the
 * decoupled {@link BlockGuard} judgment used by follow / post / walk to intercept blocked parties.
 */
@Service
public class BlockService implements BlockUseCase, BlockGuard {

    private final BlockRepository blockRepository;
    private final PetQuery petQuery;
    private final UserRepository userRepository;

    public BlockService(BlockRepository blockRepository, PetQuery petQuery, UserRepository userRepository) {
        this.blockRepository = blockRepository;
        this.petQuery = petQuery;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public BlockView createBlock(Long blockerId, BlockCommand command) {
        Block block = Block.create(blockerId, command.level(), command.targetPetId(), command.targetAccountId());
        if (block.getLevel() == BlockLevel.PET) {
            if (petQuery.findOwnerId(command.targetPetId()).isEmpty()) {
                throw new SocialException(SocialErrorCode.BLOCK_CONFLICT);
            }
            if (blockRepository.existsActiveBlock(blockerId, command.targetPetId(), null)) {
                throw new SocialException(SocialErrorCode.BLOCK_CONFLICT);
            }
        } else {
            if (userRepository.findById(command.targetAccountId()).isEmpty()) {
                throw new SocialException(SocialErrorCode.BLOCK_CONFLICT);
            }
            if (blockRepository.existsActiveBlock(blockerId, null, command.targetAccountId())) {
                throw new SocialException(SocialErrorCode.BLOCK_CONFLICT);
            }
        }
        return toView(blockRepository.save(block));
    }

    @Override
    @Transactional
    public void revokeBlock(Long blockerId, Long blockId) {
        Block block = blockRepository.findById(blockId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!block.getBlockerId().equals(blockerId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
        block.revoke();
        blockRepository.update(block);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlocked(Long blockerUserId, Long targetPetId) {
        Long ownerId = petQuery.findOwnerId(targetPetId).orElse(null);
        return blockRepository.existsActiveBlock(blockerUserId, targetPetId, ownerId);
    }

    private BlockView toView(Block block) {
        return new BlockView(
                block.getId(),
                block.getLevel().name(),
                block.getTargetPetId(),
                block.getTargetAccountId(),
                block.getStatus().name(),
                block.getCreatedAt(),
                block.getUpdatedAt());
    }
}
