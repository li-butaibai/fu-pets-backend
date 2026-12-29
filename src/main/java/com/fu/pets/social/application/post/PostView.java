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
        LocalDateTime updatedAt,
        boolean liked,
        boolean followed) {

    /**
     * Returns a copy of this view with the per-current-pet interaction flags filled in. The flags
     * default to {@code false} for views that are not enriched with a current pet.
     */
    public PostView withInteraction(boolean liked, boolean followed) {
        return new PostView(id, authorPetId, text, photos, visibility, status, likeCount, createdAt,
                updatedAt, liked, followed);
    }
}
