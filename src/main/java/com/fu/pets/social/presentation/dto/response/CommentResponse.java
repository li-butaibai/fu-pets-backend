package com.fu.pets.social.presentation.dto.response;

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
}
