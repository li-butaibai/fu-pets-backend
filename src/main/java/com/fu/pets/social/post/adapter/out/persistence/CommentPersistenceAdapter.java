package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.application.port.out.CommentRepository;
import com.fu.pets.social.post.domain.Comment;
import org.springframework.stereotype.Component;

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
