package com.fu.pets.social.application.moderation.port.in;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

/**
 * Decoupled judgment port produced by this story. Downstream subdomains (follow / post / walk) call
 * {@link #requireNotBlocked} before accepting an interaction, without reading the block internals.
 */
public interface BlockGuard {

    /**
     * Whether {@code blockerUserId} has blocked {@code targetPetId}, either directly (pet-level) or
     * through the pet's owner (account-level).
     */
    boolean isBlocked(Long blockerUserId, Long targetPetId);

    default void requireNotBlocked(Long blockerUserId, Long targetPetId) {
        if (isBlocked(blockerUserId, targetPetId)) {
            throw new SocialException(SocialErrorCode.BLOCKED_INTERACTION);
        }
    }
}
