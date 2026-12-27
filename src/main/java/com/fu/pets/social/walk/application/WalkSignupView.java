package com.fu.pets.social.walk.application;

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
