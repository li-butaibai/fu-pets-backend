package com.fu.pets.social.notification.application.port.in;

import com.fu.pets.social.notification.application.NotificationView;

import java.util.List;

/**
 * Inbound port for the notification reading flows: list the current account's notifications
 * (time-descending) and mark one as read.
 */
public interface NotificationUseCase {

    List<NotificationView> listNotifications(Long recipientId);

    NotificationView markRead(Long recipientId, Long notificationId);
}
