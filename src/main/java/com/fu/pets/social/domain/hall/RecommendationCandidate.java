package com.fu.pets.social.domain.hall;

import java.time.LocalDateTime;

/**
 * A candidate post for the recommend feed, assembled by the application layer from the post and pet
 * read ports. {@code authorSpecies} is the canonical {@code Species} name and may be null when the
 * author's species is unknown (e.g. a since-offline pet), in which case it never matches an interest.
 */
public record RecommendationCandidate(
        Long postId,
        Long authorPetId,
        String authorSpecies,
        int likeCount,
        int commentCount,
        LocalDateTime createdAt) {
}
