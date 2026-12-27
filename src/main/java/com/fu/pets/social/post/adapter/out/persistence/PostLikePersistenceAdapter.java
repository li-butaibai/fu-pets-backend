package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.application.port.out.PostLikeRepository;
import com.fu.pets.social.post.domain.PostLike;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Outbound adapter: adapts the like child-entity port to Spring Data JPA.
 */
@Component
public class PostLikePersistenceAdapter implements PostLikeRepository {

    private final PostLikeJpaRepository postLikeJpaRepository;

    public PostLikePersistenceAdapter(PostLikeJpaRepository postLikeJpaRepository) {
        this.postLikeJpaRepository = postLikeJpaRepository;
    }

    @Override
    public PostLike save(PostLike like) {
        PostLikeJpaEntity saved = postLikeJpaRepository.save(toEntity(like));
        like.setId(saved.getId());
        return like;
    }

    @Override
    public void delete(Long postId, Long petId) {
        postLikeJpaRepository.deleteByPostIdAndPetId(postId, petId);
    }

    @Override
    public boolean exists(Long postId, Long petId) {
        return postLikeJpaRepository.existsByPostIdAndPetId(postId, petId);
    }

    @Override
    public List<Long> findPostIdsByPetIdIn(Collection<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return List.of();
        }
        return postLikeJpaRepository.findPostIdByPetIdIn(petIds);
    }

    private PostLikeJpaEntity toEntity(PostLike like) {
        PostLikeJpaEntity entity = new PostLikeJpaEntity();
        entity.setId(like.getId());
        entity.setPostId(like.getPostId());
        entity.setPetId(like.getPetId());
        entity.setCreatedAt(like.getCreatedAt());
        entity.setUpdatedAt(like.getUpdatedAt());
        return entity;
    }
}
