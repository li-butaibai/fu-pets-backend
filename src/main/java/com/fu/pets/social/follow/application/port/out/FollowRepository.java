package com.fu.pets.social.follow.application.port.out;

import com.fu.pets.social.follow.domain.Follow;
import com.fu.pets.social.follow.domain.FollowStatus;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the follow aggregate. Persists the relationship and answers the follow /
 * follower list queries used by the use case.
 */
public interface FollowRepository {

    Follow save(Follow follow);

    Follow update(Follow follow);

    Optional<Follow> findById(Long id);

    void deleteById(Long id);

    Optional<Follow> findByFollowerAndFollowing(Long followerPetId, Long followingPetId);

    List<Follow> findByFollowerAndStatus(Long followerPetId, FollowStatus status);

    List<Follow> findByFollowingAndStatus(Long followingPetId, FollowStatus status);
}
