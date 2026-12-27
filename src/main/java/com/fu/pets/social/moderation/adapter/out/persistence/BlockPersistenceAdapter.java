package com.fu.pets.social.moderation.adapter.out.persistence;

import com.fu.pets.social.moderation.application.port.out.BlockRepository;
import com.fu.pets.social.moderation.domain.Block;
import com.fu.pets.social.moderation.domain.BlockStatus;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Outbound adapter: adapts the block aggregate port to Spring Data JPA.
 */
@Component
public class BlockPersistenceAdapter implements BlockRepository {

    private final BlockJpaRepository blockJpaRepository;

    public BlockPersistenceAdapter(BlockJpaRepository blockJpaRepository) {
        this.blockJpaRepository = blockJpaRepository;
    }

    @Override
    public Block save(Block block) {
        BlockJpaEntity saved = blockJpaRepository.save(toEntity(block));
        block.setId(saved.getId());
        return block;
    }

    @Override
    public Block update(Block block) {
        return toDomain(blockJpaRepository.save(toEntity(block)));
    }

    @Override
    public Optional<Block> findById(Long id) {
        return blockJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public boolean existsActiveBlock(Long blockerId, Long targetPetId, Long targetAccountId) {
        if (targetPetId != null && blockJpaRepository
                .existsByBlockerIdAndStatusAndTargetPetId(blockerId, BlockStatus.ACTIVE, targetPetId)) {
            return true;
        }
        return targetAccountId != null && blockJpaRepository
                .existsByBlockerIdAndStatusAndTargetAccountId(blockerId, BlockStatus.ACTIVE, targetAccountId);
    }

    private Block toDomain(BlockJpaEntity entity) {
        Block block = new Block();
        block.setId(entity.getId());
        block.setBlockerId(entity.getBlockerId());
        block.setLevel(entity.getLevel());
        block.setTargetPetId(entity.getTargetPetId());
        block.setTargetAccountId(entity.getTargetAccountId());
        block.setStatus(entity.getStatus());
        block.setCreatedAt(entity.getCreatedAt());
        block.setUpdatedAt(entity.getUpdatedAt());
        return block;
    }

    private BlockJpaEntity toEntity(Block block) {
        BlockJpaEntity entity = new BlockJpaEntity();
        entity.setId(block.getId());
        entity.setBlockerId(block.getBlockerId());
        entity.setLevel(block.getLevel());
        entity.setTargetPetId(block.getTargetPetId());
        entity.setTargetAccountId(block.getTargetAccountId());
        entity.setStatus(block.getStatus());
        entity.setCreatedAt(block.getCreatedAt());
        entity.setUpdatedAt(block.getUpdatedAt());
        return entity;
    }
}
