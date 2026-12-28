package com.fu.pets.social.presentation;

import com.fu.pets.social.application.post.CommentView;

import java.time.LocalDateTime;

/**
 * REST response for a comment or one-level reply.
 */
public record CommentResponse(
        Long id,
        Long postId,
        Long authorPetId,
        Long parentId,
        String content,
        LocalDateTime createdAt) {

    public static CommentResponse from(CommentView view) {
        return new CommentResponse(
                view.id(),
                view.postId(),
                view.authorPetId(),
                view.parentId(),
                view.content(),
                view.createdAt());
    }
}
