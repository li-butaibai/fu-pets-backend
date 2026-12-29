package com.fu.pets.social.presentation.dto.response;

import java.time.LocalDateTime;

/**
 * REST response for a follow relationship.
 */
public record FollowResponse(
        Long id,
        Long followerPetId,
        Long followingPetId,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
