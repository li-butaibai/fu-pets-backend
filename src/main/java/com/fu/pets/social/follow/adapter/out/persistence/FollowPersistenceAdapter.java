package com.fu.pets.social.follow.adapter.out.persistence;

import com.fu.pets.social.follow.application.port.out.FollowRepository;
import com.fu.pets.social.follow.domain.Follow;
import com.fu.pets.social.follow.domain.FollowStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the follow aggregate port to Spring Data JPA.
 */
@Component
public class FollowPersistenceAdapter implements FollowRepository {

    private final FollowJpaRepository followJpaRepository;

    public FollowPersistenceAdapter(FollowJpaRepository followJpaRepository) {
        this.followJpaRepository = followJpaRepository;
    }

    @Override
    public Follow save(Follow follow) {
        FollowJpaEntity saved = followJpaRepository.save(toEntity(follow));
        follow.setId(saved.getId());
        return follow;
    }

    @Override
    public Follow update(Follow follow) {
        return toDomain(followJpaRepository.save(toEntity(follow)));
    }

    @Override
    public Optional<Follow> findById(Long id) {
        return followJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public void deleteById(Long id) {
        followJpaRepository.deleteById(id);
    }

    @Override
    public Optional<Follow> findByFollowerAndFollowing(Long followerPetId, Long followingPetId) {
        return followJpaRepository.findByFollowerPetIdAndFollowingPetId(followerPetId, followingPetId)
                .map(this::toDomain);
    }

    @Override
    public List<Follow> findByFollowerAndStatus(Long followerPetId, FollowStatus status) {
        return followJpaRepository.findByFollowerPetIdAndStatus(followerPetId, status).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Follow> findByFollowingAndStatus(Long followingPetId, FollowStatus status) {
        return followJpaRepository.findByFollowingPetIdAndStatus(followingPetId, status).stream()
                .map(this::toDomain)
                .toList();
    }

    private Follow toDomain(FollowJpaEntity entity) {
        Follow follow = new Follow();
        follow.setId(entity.getId());
        follow.setFollowerPetId(entity.getFollowerPetId());
        follow.setFollowingPetId(entity.getFollowingPetId());
        follow.setStatus(entity.getStatus());
        follow.setCreatedAt(entity.getCreatedAt());
        follow.setUpdatedAt(entity.getUpdatedAt());
        return follow;
    }

    private FollowJpaEntity toEntity(Follow follow) {
        FollowJpaEntity entity = new FollowJpaEntity();
        entity.setId(follow.getId());
        entity.setFollowerPetId(follow.getFollowerPetId());
        entity.setFollowingPetId(follow.getFollowingPetId());
        entity.setStatus(follow.getStatus());
        entity.setCreatedAt(follow.getCreatedAt());
        entity.setUpdatedAt(follow.getUpdatedAt());
        return entity;
    }
}
