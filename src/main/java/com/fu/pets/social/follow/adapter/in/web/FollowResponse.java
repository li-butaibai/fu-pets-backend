package com.fu.pets.social.follow.adapter.in.web;

import com.fu.pets.social.follow.application.FollowView;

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

    public static FollowResponse from(FollowView view) {
        return new FollowResponse(
                view.id(),
                view.followerPetId(),
                view.followingPetId(),
                view.status(),
                view.createdAt(),
                view.updatedAt());
    }
}
