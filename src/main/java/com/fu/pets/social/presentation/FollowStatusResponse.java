package com.fu.pets.social.presentation;

import com.fu.pets.social.domain.follow.FollowStatus;

/**
 * REST response for the follow-status read: the current pet's relationship status toward the target
 * pet, reported as NONE when no relationship exists.
 */
public record FollowStatusResponse(String status) {

    public static FollowStatusResponse from(FollowStatus status) {
        return new FollowStatusResponse(status == null ? "NONE" : status.name());
    }
}
