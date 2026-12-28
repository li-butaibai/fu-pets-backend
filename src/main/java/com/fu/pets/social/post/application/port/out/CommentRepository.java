package com.fu.pets.social.post.application.port.out;

import com.fu.pets.social.post.domain.Comment;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Outbound port for the Comment child entity.
 */
public interface CommentRepository {

    Comment save(Comment comment);

    Comment update(Comment comment);

    Optional<Comment> findById(Long id);

    /**
     * Number of non-deleted comments per post id.
     */
    Map<Long, Integer> countByPostIdIn(Collection<Long> postIds);

    /**
     * Non-deleted comments (top-level and one-level replies) of the given post, ordered by creation
     * time ascending.
     */
    List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId);

    /**
     * Distinct post ids commented on (non-deleted comments) by any of the given author pets.
     */
    List<Long> findPostIdsByAuthorPetIdIn(Collection<Long> authorPetIds);
}
