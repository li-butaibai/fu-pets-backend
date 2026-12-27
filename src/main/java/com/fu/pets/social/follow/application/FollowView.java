package com.fu.pets.social.follow.application;

import java.time.LocalDateTime;

/**
 * Read model for a follow relationship.
 */
public record FollowView(
        Long id,
        Long followerPetId,
        Long followingPetId,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
