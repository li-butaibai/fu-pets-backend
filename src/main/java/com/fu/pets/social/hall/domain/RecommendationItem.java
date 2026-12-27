package com.fu.pets.social.hall.domain;

/**
 * A scored candidate in the recommend feed. {@code authorSpecies} and {@code authorPetId} are kept so
 * the diversity reorder can classify exploration vs exploitation without re-reading the source.
 */
public record RecommendationItem(
        Long postId,
        Long authorPetId,
        String authorSpecies,
        double score) {
}
