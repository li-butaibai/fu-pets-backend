package com.fu.pets.social.application.post;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model for a post.
 */
public record PostView(
        Long id,
        Long authorPetId,
        String text,
        List<String> photos,
        String visibility,
        String status,
        int likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
