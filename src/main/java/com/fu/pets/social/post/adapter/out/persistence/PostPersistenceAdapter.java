package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.application.port.out.PostRepository;
import com.fu.pets.social.post.domain.Post;
import com.fu.pets.social.post.domain.PostStatus;
import com.fu.pets.social.post.domain.Visibility;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the post aggregate port to Spring Data JPA.
 */
@Component
public class PostPersistenceAdapter implements PostRepository {

    private final PostJpaRepository postJpaRepository;

    public PostPersistenceAdapter(PostJpaRepository postJpaRepository) {
        this.postJpaRepository = postJpaRepository;
    }

    @Override
    public Post save(Post post) {
        PostJpaEntity saved = postJpaRepository.save(toEntity(post));
        post.setId(saved.getId());
        return post;
    }

    @Override
    public Post update(Post post) {
        return toDomain(postJpaRepository.save(toEntity(post)));
    }

    @Override
    public Optional<Post> findById(Long id) {
        return postJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Post> findByAuthorPetIdInAndStatusAndVisibilityInOrderByCreatedAtDesc(
            Collection<Long> authorPetIds, PostStatus status, Collection<Visibility> visibilities) {
        return postJpaRepository.findByAuthorPetIdInAndStatusAndVisibilityInOrderByCreatedAtDesc(
                        authorPetIds, status, visibilities)
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<Long> findAuthorPetIdsByIdIn(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return List.of();
        }
        return postJpaRepository.findAuthorPetIdByIdIn(postIds);
    }

    private Post toDomain(PostJpaEntity entity) {
        Post post = new Post();
        post.setId(entity.getId());
        post.setAuthorPetId(entity.getAuthorPetId());
        post.setText(entity.getText());
        post.setPhotos(entity.getPhotos());
        post.setVisibility(entity.getVisibility());
        post.setStatus(entity.getStatus());
        post.setLikeCount(entity.getLikeCount());
        post.setCreatedAt(entity.getCreatedAt());
        post.setUpdatedAt(entity.getUpdatedAt());
        return post;
    }

    private PostJpaEntity toEntity(Post post) {
        PostJpaEntity entity = new PostJpaEntity();
        entity.setId(post.getId());
        entity.setAuthorPetId(post.getAuthorPetId());
        entity.setText(post.getText());
        entity.setPhotos(post.getPhotos());
        entity.setVisibility(post.getVisibility());
        entity.setStatus(post.getStatus());
        entity.setLikeCount(post.getLikeCount());
        entity.setCreatedAt(post.getCreatedAt());
        entity.setUpdatedAt(post.getUpdatedAt());
        return entity;
    }
}
