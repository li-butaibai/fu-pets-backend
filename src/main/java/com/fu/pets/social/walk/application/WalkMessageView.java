package com.fu.pets.social.walk.application;

import java.time.LocalDateTime;

/**
 * Read model for a message under a walk.
 */
public record WalkMessageView(
        Long id,
        Long petId,
        String content,
        LocalDateTime createdAt) {
}
