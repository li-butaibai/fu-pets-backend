package com.fu.pets.social.presentation.dto.response;

import java.time.LocalDateTime;

/**
 * REST response for a notification.
 */
public record NotificationResponse(
        Long id,
        String type,
        String refType,
        Long refId,
        boolean read,
        LocalDateTime createdAt) {
}
