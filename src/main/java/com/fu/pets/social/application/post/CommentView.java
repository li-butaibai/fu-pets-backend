package com.fu.pets.social.application.post;

import java.time.LocalDateTime;

/**
 * Read model for a comment or one-level reply.
 */
public record CommentView(
        Long id,
        Long postId,
        Long authorPetId,
        Long parentId,
        String content,
        LocalDateTime createdAt) {
}
