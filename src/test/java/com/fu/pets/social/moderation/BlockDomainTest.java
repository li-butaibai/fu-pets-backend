package com.fu.pets.social.moderation;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.moderation.domain.Block;
import com.fu.pets.social.moderation.domain.BlockLevel;
import com.fu.pets.social.moderation.domain.BlockStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Block aggregate: the two levels, the level/target pairing rule, the
 * revoke transition and the failure branches mapped to stable social error codes.
 */
class BlockDomainTest {

    private static final long BLOCKER_ID = 1L;
    private static final long TARGET_PET_ID = 10L;
    private static final long TARGET_ACCOUNT_ID = 20L;

    // T1 / AC1
    @Test
    void createPetBlockSetsPetTarget() {
        Block block = Block.create(BLOCKER_ID, "PET", TARGET_PET_ID, null);

        assertThat(block.isActive()).isTrue();
        assertThat(block.getLevel()).isEqualTo(BlockLevel.PET);
        assertThat(block.getTargetPetId()).isEqualTo(TARGET_PET_ID);
        assertThat(block.getTargetAccountId()).isNull();
        assertThat(block.getBlockerId()).isEqualTo(BLOCKER_ID);
    }

    // T2 / AC2
    @Test
    void createAccountBlockSetsAccountTarget() {
        Block block = Block.create(BLOCKER_ID, "ACCOUNT", null, TARGET_ACCOUNT_ID);

        assertThat(block.isActive()).isTrue();
        assertThat(block.getLevel()).isEqualTo(BlockLevel.ACCOUNT);
        assertThat(block.getTargetAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(block.getTargetPetId()).isNull();
    }

    // T3 / AC3
    @Test
    void revokeSetsRevoked() {
        Block block = Block.create(BLOCKER_ID, "PET", TARGET_PET_ID, null);
        block.revoke();

        assertThat(block.getStatus()).isEqualTo(BlockStatus.REVOKED);
        assertThat(block.isActive()).isFalse();
    }

    // T4 — failure branches
    @Test
    void createRejectsInvalidLevelAndMissingTarget() {
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(BLOCKER_ID, "BIRD", TARGET_PET_ID, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(BLOCKER_ID, null, TARGET_PET_ID, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(BLOCKER_ID, "  ", TARGET_PET_ID, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(BLOCKER_ID, "PET", null, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(BLOCKER_ID, "ACCOUNT", null, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Block.create(null, "PET", TARGET_PET_ID, null));
    }

    // level is case-insensitive and the irrelevant target is dropped, matching the two-level model
    @Test
    void createNormalizesLevelAndDropsIrrelevantTarget() {
        Block petBlock = Block.create(BLOCKER_ID, " pet ", TARGET_PET_ID, TARGET_ACCOUNT_ID);
        assertThat(petBlock.getLevel()).isEqualTo(BlockLevel.PET);
        assertThat(petBlock.getTargetPetId()).isEqualTo(TARGET_PET_ID);
        assertThat(petBlock.getTargetAccountId()).isNull();

        Block accountBlock = Block.create(BLOCKER_ID, "account", TARGET_PET_ID, TARGET_ACCOUNT_ID);
        assertThat(accountBlock.getLevel()).isEqualTo(BlockLevel.ACCOUNT);
        assertThat(accountBlock.getTargetAccountId()).isEqualTo(TARGET_ACCOUNT_ID);
        assertThat(accountBlock.getTargetPetId()).isNull();
    }

    private void assertErrorCode(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
