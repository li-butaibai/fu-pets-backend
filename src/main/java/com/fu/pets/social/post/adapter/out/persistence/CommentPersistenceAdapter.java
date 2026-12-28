package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.application.port.out.CommentRepository;
import com.fu.pets.social.post.domain.Comment;
import com.fu.pets.social.post.domain.PostStatus;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Outbound adapter: adapts the comment child-entity port to Spring Data JPA.
 */
@Component
public class CommentPersistenceAdapter implements CommentRepository {

    private final CommentJpaRepository commentJpaRepository;

    public CommentPersistenceAdapter(CommentJpaRepository commentJpaRepository) {
        this.commentJpaRepository = commentJpaRepository;
    }

    @Override
    public Comment save(Comment comment) {
        CommentJpaEntity saved = commentJpaRepository.save(toEntity(comment));
        comment.setId(saved.getId());
        return comment;
    }

    @Override
    public Comment update(Comment comment) {
        return toDomain(commentJpaRepository.save(toEntity(comment)));
    }

    @Override
    public Optional<Comment> findById(Long id) {
        return commentJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId) {
        return commentJpaRepository.findByPostIdAndStatusOrderByCreatedAtAsc(postId, PostStatus.NORMAL).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Map<Long, Integer> countByPostIdIn(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> counts = new LinkedHashMap<>();
        for (Object[] row : commentJpaRepository.countByPostIdIn(postIds, PostStatus.NORMAL)) {
            counts.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return counts;
    }

    @Override
    public List<Long> findPostIdsByAuthorPetIdIn(Collection<Long> authorPetIds) {
        if (authorPetIds == null || authorPetIds.isEmpty()) {
            return List.of();
        }
        return commentJpaRepository.findPostIdByAuthorPetIdIn(authorPetIds, PostStatus.NORMAL);
    }

    private Comment toDomain(CommentJpaEntity entity) {
        Comment comment = new Comment();
        comment.setId(entity.getId());
        comment.setPostId(entity.getPostId());
        comment.setAuthorPetId(entity.getAuthorPetId());
        comment.setParentId(entity.getParentId());
        comment.setContent(entity.getContent());
        comment.setStatus(entity.getStatus());
        comment.setCreatedAt(entity.getCreatedAt());
        comment.setUpdatedAt(entity.getUpdatedAt());
        return comment;
    }

    private CommentJpaEntity toEntity(Comment comment) {
        CommentJpaEntity entity = new CommentJpaEntity();
        entity.setId(comment.getId());
        entity.setPostId(comment.getPostId());
        entity.setAuthorPetId(comment.getAuthorPetId());
        entity.setParentId(comment.getParentId());
        entity.setContent(comment.getContent());
        entity.setStatus(comment.getStatus());
        entity.setCreatedAt(comment.getCreatedAt());
        entity.setUpdatedAt(comment.getUpdatedAt());
        return entity;
    }
}
