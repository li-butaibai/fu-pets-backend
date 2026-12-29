package com.fu.pets.social.application.notification.port.in;

import com.fu.pets.social.application.notification.NotificationView;

import java.util.List;

/**
 * Inbound port for the notification reading flows: list the current account's notifications
 * (time-descending) and mark one as read.
 */
public interface NotificationUseCase {

    List<NotificationView> listNotifications(Long recipientId);

    NotificationView markRead(Long recipientId, Long notificationId);
}
