package com.fu.pets.social.notification.application;

import java.time.LocalDateTime;

/**
 * Read model for a notification, assembled straight from the query model (no aggregate rehydration).
 */
public record NotificationView(
        Long id,
        String type,
        String refType,
        Long refId,
        boolean read,
        LocalDateTime createdAt) {
}
