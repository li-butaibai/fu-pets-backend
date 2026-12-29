package com.fu.pets.social.application.walk;

import java.time.LocalDateTime;

/**
 * Read model for a walk signup.
 */
public record WalkSignupView(
        Long id,
        Long petId,
        String status,
        LocalDateTime createdAt) {
}
