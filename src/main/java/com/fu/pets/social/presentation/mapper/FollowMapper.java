package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.follow.FollowView;
import com.fu.pets.social.domain.follow.FollowStatus;
import com.fu.pets.social.presentation.dto.response.FollowResponse;
import com.fu.pets.social.presentation.dto.response.FollowStatusResponse;

/**
 * Maps the follow read model to its REST response DTOs. Stateless utility.
 */
public final class FollowMapper {

    private FollowMapper() {
    }

    public static FollowResponse toResponse(FollowView view) {
        return new FollowResponse(
                view.id(),
                view.followerPetId(),
                view.followingPetId(),
                view.status(),
                view.createdAt(),
                view.updatedAt());
    }

    public static FollowStatusResponse toStatusResponse(FollowStatus status) {
        return new FollowStatusResponse(status == null ? "NONE" : status.name());
    }
}
