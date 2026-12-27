package com.fu.pets.social.follow.adapter.out.persistence;

import com.fu.pets.social.follow.domain.FollowStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FollowJpaRepository extends JpaRepository<FollowJpaEntity, Long> {

    Optional<FollowJpaEntity> findByFollowerPetIdAndFollowingPetId(Long followerPetId, Long followingPetId);

    List<FollowJpaEntity> findByFollowerPetIdAndStatus(Long followerPetId, FollowStatus status);

    List<FollowJpaEntity> findByFollowingPetIdAndStatus(Long followingPetId, FollowStatus status);
}
