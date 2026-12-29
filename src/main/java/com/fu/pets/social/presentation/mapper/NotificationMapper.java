package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.notification.NotificationView;
import com.fu.pets.social.presentation.dto.response.NotificationResponse;

/**
 * Maps the notification read model to its REST response DTO. Stateless utility.
 */
public final class NotificationMapper {

    private NotificationMapper() {
    }

    public static NotificationResponse toResponse(NotificationView view) {
        return new NotificationResponse(
                view.id(),
                view.type(),
                view.refType(),
                view.refId(),
                view.read(),
                view.createdAt());
    }
}
