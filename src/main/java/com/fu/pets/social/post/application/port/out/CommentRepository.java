package com.fu.pets.social.post.application.port.out;

import com.fu.pets.social.post.domain.Comment;

import java.util.Optional;

/**
 * Outbound port for the Comment child entity.
 */
public interface CommentRepository {

    Comment save(Comment comment);

    Comment update(Comment comment);

    Optional<Comment> findById(Long id);
}
