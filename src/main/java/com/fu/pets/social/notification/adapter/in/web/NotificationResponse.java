package com.fu.pets.social.notification.adapter.in.web;

import com.fu.pets.social.notification.application.NotificationView;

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

    public static NotificationResponse from(NotificationView view) {
        return new NotificationResponse(
                view.id(),
                view.type(),
                view.refType(),
                view.refId(),
                view.read(),
                view.createdAt());
    }
}
