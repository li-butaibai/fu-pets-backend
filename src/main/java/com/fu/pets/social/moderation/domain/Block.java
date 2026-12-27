package com.fu.pets.social.moderation.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Block aggregate root. A pet-level block targets one pet, an account-level block targets one account
 * and cascades to every pet it owns. The level and its matching target form the aggregate invariant.
 */
public class Block {

    private Long id;
    private Long blockerId;
    private BlockLevel level;
    private Long targetPetId;
    private Long targetAccountId;
    private BlockStatus status = BlockStatus.ACTIVE;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Block() {
    }

    public static Block create(Long blockerId, String levelRaw, Long targetPetId, Long targetAccountId) {
        Block block = new Block();
        if (blockerId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        block.blockerId = blockerId;
        block.level = parseLevel(levelRaw);
        if (block.level == BlockLevel.PET) {
            if (targetPetId == null) {
                throw new SocialException(SocialErrorCode.BAD_REQUEST);
            }
            block.targetPetId = targetPetId;
            block.targetAccountId = null;
        } else {
            if (targetAccountId == null) {
                throw new SocialException(SocialErrorCode.BAD_REQUEST);
            }
            block.targetAccountId = targetAccountId;
            block.targetPetId = null;
        }
        block.createdAt = LocalDateTime.now();
        block.updatedAt = block.createdAt;
        return block;
    }

    public void revoke() {
        this.status = BlockStatus.REVOKED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return status == BlockStatus.ACTIVE;
    }

    private static BlockLevel parseLevel(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        try {
            return BlockLevel.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBlockerId() {
        return blockerId;
    }

    public void setBlockerId(Long blockerId) {
        this.blockerId = blockerId;
    }

    public BlockLevel getLevel() {
        return level;
    }

    public void setLevel(BlockLevel level) {
        this.level = level;
    }

    public Long getTargetPetId() {
        return targetPetId;
    }

    public void setTargetPetId(Long targetPetId) {
        this.targetPetId = targetPetId;
    }

    public Long getTargetAccountId() {
        return targetAccountId;
    }

    public void setTargetAccountId(Long targetAccountId) {
        this.targetAccountId = targetAccountId;
    }

    public BlockStatus getStatus() {
        return status;
    }

    public void setStatus(BlockStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
