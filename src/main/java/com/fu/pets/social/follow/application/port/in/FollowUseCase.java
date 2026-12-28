package com.fu.pets.social.follow.application.port.in;

import com.fu.pets.social.follow.application.FollowView;
import com.fu.pets.social.follow.domain.FollowStatus;
import com.fu.pets.social.pet.application.PetView;

import java.util.List;

/**
 * Inbound port for the follow flows: follow (direct or approval-gated), unfollow / withdraw,
 * approve / reject a follow request, and list the following / followers keyed to the current pet.
 */
public interface FollowUseCase {

    FollowView follow(Long userId, Long followerPetId, Long targetPetId);

    void unfollow(Long userId, Long followerPetId, Long targetPetId);

    FollowView approve(Long userId, Long followRequestId);

    FollowView reject(Long userId, Long followRequestId);

    List<PetView> listFollowing(Long userId, Long petId);

    List<PetView> listFollowers(Long userId, Long petId);

    /**
     * Follow status of the current pet (follower) toward the target pet, or {@code null} when there
     * is no follow relationship between the two pets (reported as NONE by the adapter). The current
     * pet is re-validated against the account.
     */
    FollowStatus getFollowStatus(Long userId, Long currentPetId, Long targetPetId);
}
