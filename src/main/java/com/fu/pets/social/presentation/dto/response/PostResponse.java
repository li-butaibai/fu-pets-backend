package com.fu.pets.social.presentation.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST response for a post.
 */
public record PostResponse(
        Long id,
        Long authorPetId,
        String text,
        List<String> photos,
        String visibility,
        String status,
        int likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean liked,
        boolean followed) {
}
