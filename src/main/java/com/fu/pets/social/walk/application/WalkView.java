package com.fu.pets.social.walk.application;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model for a walk invitation. The nested lists ({@code signups} / {@code messages} /
 * {@code checkedInPetIds}) are populated only for the detail view and are {@code null} in the
 * summary (list / command) view.
 */
public record WalkView(
        Long id,
        Long initiatorPetId,
        LocalDateTime dateTime,
        String city,
        String district,
        String location,
        String note,
        Integer maxPets,
        String status,
        int signupCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<WalkSignupView> signups,
        List<WalkMessageView> messages,
        List<Long> checkedInPetIds) {
}
